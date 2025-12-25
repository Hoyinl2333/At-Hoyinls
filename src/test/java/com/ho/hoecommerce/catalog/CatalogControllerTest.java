package com.ho.hoecommerce.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ho.hoecommerce.catalog.api.CatalogController;
import com.ho.hoecommerce.catalog.api.dto.PageProductSummary;
import com.ho.hoecommerce.catalog.api.dto.ProductSummary;
import com.ho.hoecommerce.catalog.model.ProductStatus;
import com.ho.hoecommerce.catalog.service.ProductQueryService;
import com.ho.hoecommerce.common.api.ApiExceptionHandler;
import com.ho.hoecommerce.common.api.ApiResponseAdvice;
import com.ho.hoecommerce.common.security.RestAccessDeniedHandler;
import com.ho.hoecommerce.common.security.RestAuthenticationEntryPoint;
import com.ho.hoecommerce.common.trace.TraceIdFilter;
import com.ho.hoecommerce.config.OpenApiConfig;
import com.ho.hoecommerce.config.SecurityConfig;
import com.ho.hoecommerce.customer.service.CustomerEventService;
import com.ho.hoecommerce.support.WebMvcTestConfig;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;

@WebMvcTest(controllers = CatalogController.class)
@Import({
        WebMvcTestConfig.class,
        SecurityConfig.class,
        OpenApiConfig.class,
        TraceIdFilter.class,
        ApiResponseAdvice.class,
        ApiExceptionHandler.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class CatalogControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ProductQueryService productQueryService;

    @MockitoBean
    CustomerEventService customerEventService;

    @Test
    void listProducts_anonymous_ok() throws Exception {
        PageProductSummary resp = new PageProductSummary(
                List.of(new ProductSummary(1L, "p", BigDecimal.valueOf(1.23), 10, ProductStatus.ON_SALE, null, List.of())),
                1,
                20,
                1
        );
        org.mockito.Mockito.when(productQueryService.listForCustomer(
                        ArgumentMatchers.anyInt(),
                        ArgumentMatchers.anyInt(),
                        ArgumentMatchers.any(),
                        ArgumentMatchers.any()))
                .thenReturn(resp);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items[0].id").value(1));
    }
}
