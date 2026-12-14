package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.engine.SlotBudgetCalculator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class SlotBudgetCalculatorTest {
    private final SlotBudgetCalculator calculator = new SlotBudgetCalculator();

    @Test
    void computesRemainingSlotsAfterReservedBuffer() {
        assertEquals(6, calculator.computeAvailableSlots(10, 2, 2));
        assertEquals(0, calculator.computeAvailableSlots(10, 8, 2));
    }

    @Test
    void neverReturnsNegativeWhenOverCapacityOrReservedExceedsMax() {
        assertEquals(0, calculator.computeAvailableSlots(10, 12, 2));
        assertEquals(0, calculator.computeAvailableSlots(2, 0, 5));
        assertEquals(0, calculator.computeAvailableSlots(0, 0, 2));
    }
}
