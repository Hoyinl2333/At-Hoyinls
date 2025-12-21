package com.ho.hoecommerce.reporting.service;

import com.ho.hoecommerce.common.exception.BadRequestException;
import com.ho.hoecommerce.reporting.api.dto.SalesReportItem;
import com.ho.hoecommerce.reporting.api.dto.SalesReportResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SalesReportService {
    private final JdbcTemplate jdbcTemplate;

    public SalesReportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public SalesReportResponse report(LocalDate from, LocalDate to, String groupBy) {
        if (from == null || to == null) {
            throw new BadRequestException("from/to required");
        }
        if (from.isAfter(to)) {
            throw new BadRequestException("from must be <= to");
        }
        if (groupBy != null && !groupBy.isBlank() && !"day".equalsIgnoreCase(groupBy)) {
            throw new BadRequestException("groupBy invalid");
        }

        LocalDateTime start = from.atStartOfDay();
        LocalDateTime endExclusive = to.plusDays(1).atStartOfDay();

        String sql = """
                select date(o.paid_at) as d, count(*) as c, coalesce(sum(o.pay_amount), 0) as s
                from `order` o
                where o.status in ('PAID','SHIPPED','COMPLETED')
                  and o.paid_at is not null
                  and o.paid_at >= ?
                  and o.paid_at < ?
                group by date(o.paid_at)
                order by d asc
                """;

        List<SalesReportItem> items = jdbcTemplate.query(sql, ps -> {
            ps.setObject(1, start);
            ps.setObject(2, endExclusive);
        }, (rs, rowNum) -> new SalesReportItem(
                rs.getDate("d").toLocalDate(),
                rs.getLong("c"),
                rs.getBigDecimal("s") == null ? BigDecimal.ZERO : rs.getBigDecimal("s")
        ));

        return new SalesReportResponse(items);
    }
}
