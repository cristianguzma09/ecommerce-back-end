package com.ecommerce.order.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.common.security.JwtConfig;
import com.ecommerce.common.security.SecurityConfig;
import com.ecommerce.order.domain.OrderStatus;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.service.OrderService;
import com.ecommerce.order.service.ReportService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({OrderController.class, ReportController.class})
@Import({SecurityConfig.class, JwtConfig.class})
@TestPropertySource(properties = "app.jwt.secret=test-secret-0123456789-0123456789-abcdef")
class OrderControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private OrderService orderService;
    @MockitoBean private ReportService reportService;

    @Test
    void requiresAuthentication() throws Exception {
        mvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void createsOrder() throws Exception {
        when(orderService.create(any())).thenReturn(new OrderResponse(1L, "juan", OrderStatus.CREATED, false,
                new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("90"),
                LocalDateTime.now(), List.of(), List.of("TIME_RANGE_10")));

        mvc.perform(post("/api/orders").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":1,\"quantity\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(90))
                .andExpect(jsonPath("$.appliedDiscounts[0]").value("TIME_RANGE_10"));
    }

    @Test
    void validatesOrderItems() throws Exception {
        mvc.perform(post("/api/orders").with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":1,\"quantity\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").exists());
    }

    @Test
    void reportsAreOnlyForAdmins() throws Exception {
        mvc.perform(get("/api/reports/top-products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/top-products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }
}
