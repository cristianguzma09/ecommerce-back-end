package com.ecommerce.order.discount;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.order.domain.DiscountConfig;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DiscountCalculatorTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 31, 23, 59, 59);
    private static final LocalDateTime INSIDE = LocalDateTime.of(2026, 12, 15, 10, 30);

    private DiscountCalculator calculator;
    private DiscountConfig config;

    @BeforeEach
    void setUp() {
        calculator = new DiscountCalculator(List.of(new TimeRangeDiscountRule(), new RandomOrderDiscountRule(),
                new FrequentCustomerDiscountRule()));
        config = new DiscountConfig();
        config.setStartDate(START);
        config.setEndDate(END);
        config.setActive(true);
    }

    @ParameterizedTest(name = "aleatorio={0}, frecuente={1} -> {2}%")
    @CsvSource({
        "false, false, 10",
        "false, true,  15",
        "true,  false, 50",
        "true,  true,  55"
    })
    @DisplayName("Dentro del rango aplica 10% (normal) o 50% (aleatorio) y +5% si es cliente frecuente")
    void appliesDiscountsInsideRange(boolean random, boolean frequent, String expected) {
        DiscountResult result = calculator.calculate(config, new DiscountContext(INSIDE, random, frequent));

        assertThat(result.percent()).isEqualByComparingTo(expected);
    }

    @Test
    @DisplayName("El pedido aleatorio reemplaza el 10% y reporta los codigos aplicados")
    void randomOrderReplacesTimeRangeDiscount() {
        DiscountResult result = calculator.calculate(config, new DiscountContext(INSIDE, true, true));

        assertThat(result.applied())
                .containsExactly(DiscountType.RANDOM_ORDER_50, DiscountType.FREQUENT_CUSTOMER_5)
                .doesNotContain(DiscountType.TIME_RANGE_10);
    }

    @ParameterizedTest
    @CsvSource({"true, true", "false, false", "true, false"})
    @DisplayName("Fuera del rango no aplica ningun descuento, ni siquiera el de cliente frecuente")
    void noDiscountOutsideRange(boolean random, boolean frequent) {
        DiscountResult before = calculator.calculate(config,
                new DiscountContext(START.minusSeconds(1), random, frequent));
        DiscountResult after = calculator.calculate(config, new DiscountContext(END.plusSeconds(1), random, frequent));

        assertThat(before.percent()).isZero();
        assertThat(after.percent()).isZero();
        assertThat(before.applied()).isEmpty();
    }

    @Test
    @DisplayName("Los limites del rango son inclusivos")
    void rangeLimitsAreInclusive() {
        assertThat(calculator.calculate(config, new DiscountContext(START, false, false)).percent())
                .isEqualByComparingTo("10");
        assertThat(calculator.calculate(config, new DiscountContext(END, false, false)).percent())
                .isEqualByComparingTo("10");
    }

    @Test
    @DisplayName("Con la configuracion inactiva o inexistente no hay descuento")
    void noDiscountWhenConfigInactiveOrMissing() {
        config.setActive(false);

        assertThat(calculator.calculate(config, new DiscountContext(INSIDE, true, true)).percent()).isZero();
        assertThat(calculator.calculate(null, new DiscountContext(INSIDE, true, true)).percent()).isZero();
    }

    @Test
    @DisplayName("El valor del descuento se redondea a 2 decimales")
    void discountAmountIsRounded() {
        DiscountResult result = new DiscountResult(new BigDecimal("15"), List.of());

        assertThat(result.amountFor(new BigDecimal("99.99"))).isEqualByComparingTo("15.00");
        assertThat(result.amountFor(new BigDecimal("100000"))).isEqualByComparingTo("15000.00");
    }
}
