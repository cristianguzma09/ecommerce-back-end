package com.ecommerce.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.order.domain.DiscountConfig;
import com.ecommerce.order.dto.DiscountConfigRequest;
import com.ecommerce.order.dto.DiscountConfigResponse;
import com.ecommerce.order.repository.DiscountConfigRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DiscountConfigServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Bogota");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 15, 12, 0);

    @Mock private DiscountConfigRepository repository;
    @Mock private AuditPublisher audit;

    private DiscountConfigService service;

    @BeforeEach
    void setUp() {
        service = new DiscountConfigService(repository, audit, Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE));
    }

    @Test
    @DisplayName("Actualiza el rango y reporta si el descuento esta vigente ahora")
    void updatesRange() {
        when(repository.findById(DiscountConfig.SINGLETON_ID)).thenReturn(Optional.empty());
        when(repository.save(any(DiscountConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        DiscountConfigResponse response = service.update(
                new DiscountConfigRequest(NOW.minusHours(1), NOW.plusHours(1), true, 5));

        assertThat(response.currentlyActive()).isTrue();
        assertThat(response.frequentCustomerMinOrders()).isEqualTo(5);
    }

    @Test
    @DisplayName("Rechaza un rango con fecha final anterior a la inicial")
    void rejectsInvalidRange() {
        assertThatThrownBy(() -> service.update(new DiscountConfigRequest(NOW, NOW.minusDays(1), true, null)))
                .isInstanceOf(BusinessException.class);
        verify(repository, never()).save(any());
    }
}
