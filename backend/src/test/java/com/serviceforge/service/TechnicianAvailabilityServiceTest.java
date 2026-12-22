package com.serviceforge.service;

import com.serviceforge.data.MockDataStore;
import com.serviceforge.model.Job;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TechnicianAvailabilityServiceTest {

    private MockDataStore dataStore;
    private TechnicianAvailabilityService service;

    @BeforeEach
    void setUp() {
        dataStore = new MockDataStore();
        dataStore.seed();
        service = new TechnicianAvailabilityService(dataStore);
    }

    @Test
    void booksAJobForAnAvailableTechnician() {
        LocalDateTime start = LocalDateTime.now().withHour(16).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);

        Job job = service.bookJob(1L, "New Customer", start, end);

        assertEquals("New Customer", job.getCustomerName());
        assertEquals(1L, job.getTechnicianId());
    }

    @Test
    void rejectsABookingAtAnIdenticalStartTimeAsAnExistingJob() {
        LocalDateTime start = LocalDateTime.now().withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        // Technician 1 already has a seeded job starting at 09:00 (see MockDataStore.seed()).

        assertThrows(IllegalStateException.class, () -> service.bookJob(1L, "Conflicting Customer", start, end));
    }

    @Test
    void throwsForAnUnknownTechnician() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusHours(1);

        assertThrows(IllegalArgumentException.class, () -> service.bookJob(999L, "Nobody", start, end));
    }

    @Test
    void rejectsAPartialOverlapThatStartsInsideAnExistingJob() {
        bookOnTomorrow(2L, 9, 11);

        assertThrows(IllegalStateException.class, () -> bookOnTomorrow(2L, 10, 12));
    }

    @Test
    void allowsABookingThatStartsExactlyWhenAnExistingJobEnds() {
        bookOnTomorrow(2L, 9, 11);

        assertDoesNotThrow(() -> bookOnTomorrow(2L, 11, 12));
    }

    @Test
    void allowsABookingThatEndsExactlyWhenAnExistingJobStarts() {
        bookOnTomorrow(2L, 9, 11);

        assertDoesNotThrow(() -> bookOnTomorrow(2L, 8, 9));
    }

    @Test
    void rejectsABookingThatFullyContainsAnExistingJob() {
        bookOnTomorrow(2L, 9, 11);

        assertThrows(IllegalStateException.class, () -> bookOnTomorrow(2L, 8, 12));
    }

    @Test
    void rejectsABookingWithAnIdenticalInterval() {
        bookOnTomorrow(2L, 9, 11);

        assertThrows(IllegalStateException.class, () -> bookOnTomorrow(2L, 9, 11));
    }

    @Test
    void allowsOverlappingTimesForADifferentTechnician() {
        bookOnTomorrow(2L, 9, 11);

        assertDoesNotThrow(() -> bookOnTomorrow(3L, 10, 12));
    }

    @Test
    void rejectsAnOverlapWithAnyOfMultipleExistingJobs() {
        bookOnTomorrow(2L, 9, 10);
        bookOnTomorrow(2L, 13, 14);

        assertThrows(IllegalStateException.class, () -> bookOnTomorrow(2L, 12, 30, 13, 30));
    }

    private void bookOnTomorrow(Long technicianId, int startHour, int endHour) {
        bookOnTomorrow(technicianId, startHour, 0, endHour, 0);
    }

    private void bookOnTomorrow(Long technicianId, int startHour, int startMinute, int endHour, int endMinute) {
        LocalDate day = LocalDate.now().plusDays(1);
        service.bookJob(technicianId, "Overlap Test",
                day.atTime(startHour, startMinute), day.atTime(endHour, endMinute));
    }
}
