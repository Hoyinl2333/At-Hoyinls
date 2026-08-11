package com.athoyinls.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.athoyinls.auth.model.RoleCodes;
import com.athoyinls.common.exception.ConflictException;
import com.athoyinls.common.security.CurrentUser;
import com.athoyinls.order.service.OrderService;
import com.athoyinls.payment.service.PaymentService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "app.seed.enabled=false",
        "app.outbox.enabled=false"
})
@ActiveProfiles("dev")
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_INTEGRATION_TESTS", matches = "true")
class OrderConcurrencyMySqlIT {
    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private JdbcTemplate jdbc;

    private final List<Fixture> fixtures = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (int i = fixtures.size() - 1; i >= 0; i--) {
            Fixture fixture = fixtures.get(i);
            if (fixture.paymentNo() != null) {
                jdbc.update("delete from email_outbox where biz_id = ?", fixture.paymentNo());
            }
            jdbc.update("delete from email_outbox where biz_id = ?", fixture.orderNo());
            jdbc.update("delete from payment where order_id = ?", fixture.orderId());
            jdbc.update("delete from order_item where order_id = ?", fixture.orderId());
            jdbc.update("delete from `order` where id = ?", fixture.orderId());
            for (long productId : fixture.productIds()) {
                jdbc.update("delete from product where id = ?", productId);
            }
            jdbc.update("delete from `user` where id = ?", fixture.userId());
        }
    }

    @Test
    void concurrentCancel_restoresStockExactlyOnce() throws Exception {
        Fixture fixture = createFixture(List.of(5), List.of(2), false);
        CurrentUser owner = fixture.owner();

        List<Outcome> outcomes = race(
                () -> orderService.cancelMyOrder(owner, fixture.orderNo()),
                () -> orderService.cancelMyOrder(owner, fixture.orderNo())
        );

        assertEquals(1, outcomes.stream().filter(Outcome::success).count());
        assertEquals(1, outcomes.stream().filter(o -> o.failure() instanceof ConflictException).count());
        assertEquals("CANCELED", stringValue("select status from `order` where id = ?", fixture.orderId()));
        assertEquals(7, intValue("select stock from product where id = ?", fixture.productIds().getFirst()));
    }

    @Test
    void cancelVersusPayment_allowsOnlyOneLegalTransition() throws Exception {
        Fixture fixture = createFixture(List.of(5), List.of(2), true);
        CurrentUser owner = fixture.owner();

        List<Outcome> outcomes = race(
                () -> orderService.cancelMyOrder(owner, fixture.orderNo()),
                () -> paymentService.mockConfirm(owner, fixture.paymentNo())
        );

        assertEquals(1, outcomes.stream().filter(Outcome::success).count());
        assertEquals(1, outcomes.stream().filter(o -> o.failure() instanceof ConflictException).count());

        String orderStatus = stringValue("select status from `order` where id = ?", fixture.orderId());
        String paymentStatus = stringValue("select status from payment where order_id = ?", fixture.orderId());
        int stock = intValue("select stock from product where id = ?", fixture.productIds().getFirst());
        int paymentMails = intValue(
                "select count(*) from email_outbox where biz_type = 'PAYMENT_SUCCEEDED' and biz_id = ?",
                fixture.paymentNo()
        );

        if ("CANCELED".equals(orderStatus)) {
            assertEquals("INIT", paymentStatus);
            assertEquals(7, stock);
            assertEquals(0, paymentMails);
        } else {
            assertEquals("PAID", orderStatus);
            assertEquals("SUCCESS", paymentStatus);
            assertEquals(5, stock);
            assertEquals(1, paymentMails);
        }
    }

    @Test
    void cancelRollback_restoresNeitherProductWhenSecondUpdateFails() {
        String sqlMode = jdbc.queryForObject("select @@SESSION.sql_mode", String.class);
        assertTrue(sqlMode != null && sqlMode.contains("STRICT"), "test requires MySQL strict SQL mode");
        Fixture fixture = createFixture(List.of(0, Integer.MAX_VALUE), List.of(1, 1), false);

        RuntimeException failure = assertThrows(
                RuntimeException.class,
                () -> orderService.cancelMyOrder(fixture.owner(), fixture.orderNo())
        );
        assertTrue(causeMessageContains(failure, "out of range"), "expected MySQL integer overflow");

        assertEquals("CREATED", stringValue("select status from `order` where id = ?", fixture.orderId()));
        assertEquals(0, intValue("select stock from product where id = ?", fixture.productIds().get(0)));
        assertEquals(
                Integer.MAX_VALUE,
                intValue("select stock from product where id = ?", fixture.productIds().get(1))
        );
    }

    private Fixture createFixture(List<Integer> stocks, List<Integer> quantities, boolean withPayment) {
        assertEquals(stocks.size(), quantities.size());
        String suffix = UUID.randomUUID().toString().replace("-", "");
        String orderNo = "IT-O-" + suffix;
        String paymentNo = withPayment ? "IT-P-" + suffix : null;
        String email = "it-" + suffix + "@example.com";

        jdbc.update(
                "insert into `user` (email, password_hash, status, nickname) values (?, 'not-used', 'ACTIVE', 'IT')",
                email
        );
        long userId = longValue("select id from `user` where email = ?", email);

        List<Long> productIds = new ArrayList<>();
        for (int i = 0; i < stocks.size(); i++) {
            String productName = "IT-PRODUCT-" + suffix + "-" + i;
            jdbc.update(
                    "insert into product (name, price, stock, status, version) values (?, 10.00, ?, 'ON_SALE', 0)",
                    productName,
                    stocks.get(i)
            );
            productIds.add(longValue("select id from product where name = ?", productName));
        }

        jdbc.update(
                "insert into `order` (order_no, user_id, status, total_amount, pay_amount, idempotency_key) "
                        + "values (?, ?, 'CREATED', 10.00, 10.00, ?)",
                orderNo,
                userId,
                "IT-K-" + suffix
        );
        long orderId = longValue("select id from `order` where order_no = ?", orderNo);

        for (int i = 0; i < productIds.size(); i++) {
            jdbc.update(
                    "insert into order_item (order_id, product_id, product_name_snapshot, unit_price_snapshot, quantity, line_amount) "
                            + "values (?, ?, ?, 10.00, ?, ?)",
                    orderId,
                    productIds.get(i),
                    "IT item " + i,
                    quantities.get(i),
                    10 * quantities.get(i)
            );
        }

        if (withPayment) {
            jdbc.update(
                    "insert into payment (payment_no, order_id, status, amount, provider) values (?, ?, 'INIT', 10.00, 'MOCK')",
                    paymentNo,
                    orderId
            );
        }

        Fixture fixture = new Fixture(userId, orderId, productIds, orderNo, paymentNo, email);
        fixtures.add(fixture);
        return fixture;
    }

    private List<Outcome> race(ThrowingRunnable first, ThrowingRunnable second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<Outcome> firstTask = racingTask(ready, start, first);
            Callable<Outcome> secondTask = racingTask(ready, start, second);
            Future<Outcome> firstFuture = executor.submit(firstTask);
            Future<Outcome> secondFuture = executor.submit(secondTask);
            assertTrue(ready.await(10, TimeUnit.SECONDS), "workers did not become ready");
            start.countDown();
            return List.of(firstFuture.get(15, TimeUnit.SECONDS), secondFuture.get(15, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
    }

    private Callable<Outcome> racingTask(CountDownLatch ready, CountDownLatch start, ThrowingRunnable action) {
        return () -> {
            ready.countDown();
            start.await(10, TimeUnit.SECONDS);
            try {
                action.run();
                return new Outcome(true, null);
            } catch (Throwable failure) {
                return new Outcome(false, failure);
            }
        };
    }

    private long longValue(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        if (value == null) {
            throw new IllegalStateException("expected one long value");
        }
        return value;
    }

    private int intValue(String sql, Object... args) {
        Integer value = jdbc.queryForObject(sql, Integer.class, args);
        if (value == null) {
            throw new IllegalStateException("expected one int value");
        }
        return value;
    }

    private String stringValue(String sql, Object... args) {
        String value = jdbc.queryForObject(sql, String.class, args);
        if (value == null) {
            throw new IllegalStateException("expected one string value");
        }
        return value;
    }

    private boolean causeMessageContains(Throwable failure, String expected) {
        String normalized = expected.toLowerCase(java.util.Locale.ROOT);
        for (Throwable current = failure; current != null; current = current.getCause()) {
            String message = current.getMessage();
            if (message != null && message.toLowerCase(java.util.Locale.ROOT).contains(normalized)) {
                return true;
            }
        }
        return false;
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run();
    }

    private record Outcome(boolean success, Throwable failure) {
    }

    private record Fixture(
            long userId,
            long orderId,
            List<Long> productIds,
            String orderNo,
            String paymentNo,
            String email
    ) {
        private CurrentUser owner() {
            return new CurrentUser(userId, email, List.of(RoleCodes.ROLE_ADMIN));
        }
    }
}
