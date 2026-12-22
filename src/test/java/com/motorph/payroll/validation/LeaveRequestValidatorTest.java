package com.motorph.payroll.validation;

import com.motorph.payroll.validation.LeaveRequestValidator.ValidationResult;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LeaveRequestValidator.
 * Covers leave request rules, cancellation rules, working-day math,
 * employee ID and attachment validation, and ValidationResult behavior.
 */
public class LeaveRequestValidatorTest {

    private static LocalDate futureWeekday(int daysAhead) {
        LocalDate d = LocalDate.now().plusDays(daysAhead);
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }

    // validateLeaveRequest: happy path

    @Test
    public void testValidateLeaveRequest_ValidRequest_ReturnsValid() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Vacation Leave", start, start.plusDays(2), "Family trip abroad");
        assertTrue(r.isValid());
        assertTrue(r.getErrors().isEmpty());
    }

    @Test
    public void testValidateLeaveRequest_CaseInsensitiveType_ReturnsValid() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "sick leave", start, start, "Feeling unwell, need rest");
        assertTrue(r.isValid());
    }

    // leave type errors

    @Test
    public void testValidateLeaveRequest_NullType_HasError() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                null, start, start, "Reason for leave here");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("Leave type is required"));
    }

    @Test
    public void testValidateLeaveRequest_BlankType_HasError() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "   ", start, start, "Reason for leave here");
        assertFalse(r.isValid());
    }

    @Test
    public void testValidateLeaveRequest_UnknownType_HasError() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sabbatical", start, start, "Reason for leave here");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("Invalid leave type"));
    }

    @Test
    public void testValidateLeaveRequest_AllKnownTypes_ReturnsValid() {
        LocalDate start = futureWeekday(10);
        for (String type : new String[]{"Sick Leave", "Vacation Leave", "Emergency Leave",
                "Maternity/Paternity Leave", "Bereavement Leave", "Other"}) {
            ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                    type, start, start, "A sufficiently detailed reason");
            assertTrue(r.isValid(), "type should be accepted: " + type);
        }
    }

    // date errors

    @Test
    public void testValidateLeaveRequest_NullDates_HasErrors() {
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", null, null, "Reason for leave here");
        assertFalse(r.isValid());
        assertEquals(2, r.getErrors().size());
    }

    @Test
    public void testValidateLeaveRequest_NullStartDate_HasError() {
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", null, LocalDate.now().plusDays(5), "Reason for leave here");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("Start date is required"));
    }

    @Test
    public void testValidateLeaveRequest_NullEndDate_HasError() {
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", LocalDate.now().plusDays(5), null, "Reason for leave here");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("End date is required"));
    }

    @Test
    public void testValidateLeaveRequest_PastStartDate_HasError() {
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", LocalDate.now().minusDays(5), LocalDate.now().minusDays(3),
                "Reason for leave here");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("cannot be in the past"));
    }

    @Test
    public void testValidateLeaveRequest_EndBeforeStart_HasError() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", start, start.minusDays(1), "Reason for leave here");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("on or after start date"));
    }

    @Test
    public void testValidateLeaveRequest_InsufficientNotice_HasError() {
        LocalDate start = LocalDate.now().plusDays(1);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", start, start, "Reason for leave here");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("at least 3 days in advance"));
    }

    @Test
    public void testValidateLeaveRequest_OverMaxDuration_HasError() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Vacation Leave", start, start.plusDays(30), "Long vacation time planned");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("cannot exceed 30 days"));
    }

    // reason errors and warnings

    @Test
    public void testValidateLeaveRequest_NullReason_HasError() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", start, start, null);
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("Reason for leave is required"));
    }

    @Test
    public void testValidateLeaveRequest_TooLongReason_HasError() {
        LocalDate start = futureWeekday(10);
        String longReason = "x".repeat(501);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", start, start, longReason);
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("cannot exceed 500"));
    }

    @Test
    public void testValidateLeaveRequest_ShortReason_HasWarning() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", start, start, "sick");
        assertTrue(r.isValid());
        assertFalse(r.getWarnings().isEmpty());
        assertTrue(r.getWarningMessage().contains("more detailed"));
    }

    // business-day and seasonal warnings

    @Test
    public void testValidateLeaveRequest_WeekendStart_HasWarning() {
        LocalDate saturday = LocalDate.now()
                .with(TemporalAdjusters.next(DayOfWeek.SATURDAY)).plusDays(7);
        if (saturday.isBefore(LocalDate.now().plusDays(3))) {
            saturday = saturday.plusDays(7);
        }
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Sick Leave", saturday, saturday.plusDays(2), "Reason for leave here");
        assertTrue(r.getWarnings().stream().anyMatch(w -> w.contains("weekend")));
    }

    @Test
    public void testValidateLeaveRequest_DecemberStart_HasWarning() {
        LocalDate december = LocalDate.now().withMonth(12).withDayOfMonth(15);
        if (december.isBefore(LocalDate.now().plusDays(3))) {
            december = december.plusYears(1);
        }
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Vacation Leave", december, december.plusDays(1), "Reason for leave here");
        assertTrue(r.getWarnings().stream().anyMatch(w -> w.contains("peak season")));
    }

    @Test
    public void testValidateLeaveRequest_LongDuration_HasWarning() {
        LocalDate start = futureWeekday(10);
        ValidationResult r = LeaveRequestValidator.validateLeaveRequest(
                "Vacation Leave", start, start.plusDays(15), "Reason for leave here");
        assertTrue(r.getWarnings().stream().anyMatch(w -> w.contains("Extended leave")));
    }

    // validateCancellation

    @Test
    public void testValidateCancellation_ValidPending_ReturnsValid() {
        ValidationResult r = LeaveRequestValidator.validateCancellation(
                LocalDate.now().plusDays(10), "Pending");
        assertTrue(r.isValid());
    }

    @Test
    public void testValidateCancellation_NullStatus_HasError() {
        ValidationResult r = LeaveRequestValidator.validateCancellation(
                LocalDate.now().plusDays(10), null);
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("Cannot determine leave status"));
    }

    @Test
    public void testValidateCancellation_RejectedStatus_HasError() {
        ValidationResult r = LeaveRequestValidator.validateCancellation(
                LocalDate.now().plusDays(10), "Rejected");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("rejected"));
    }

    @Test
    public void testValidateCancellation_AlreadyCancelled_HasError() {
        ValidationResult r = LeaveRequestValidator.validateCancellation(
                LocalDate.now().plusDays(10), "Cancelled");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("already been cancelled"));
    }

    @Test
    public void testValidateCancellation_NullStartDate_HasError() {
        ValidationResult r = LeaveRequestValidator.validateCancellation(null, "Pending");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("Invalid leave start date"));
    }

    @Test
    public void testValidateCancellation_TooCloseToStart_HasError() {
        ValidationResult r = LeaveRequestValidator.validateCancellation(
                LocalDate.now().plusDays(1), "Pending");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("at least 3 days before"));
    }

    @Test
    public void testValidateCancellation_PastStartDate_HasError() {
        ValidationResult r = LeaveRequestValidator.validateCancellation(
                LocalDate.now().minusDays(3), "Approved");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("already started or passed"));
    }

    // calculateWorkingDays

    @Test
    public void testCalculateWorkingDays_MondayToFriday_ReturnsFive() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        assertEquals(5, LeaveRequestValidator.calculateWorkingDays(monday, monday.plusDays(4)));
    }

    @Test
    public void testCalculateWorkingDays_FullWeek_ReturnsFive() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        assertEquals(5, LeaveRequestValidator.calculateWorkingDays(monday, monday.plusDays(6)));
    }

    @Test
    public void testCalculateWorkingDays_WeekendOnly_ReturnsZero() {
        LocalDate saturday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY));
        assertEquals(0, LeaveRequestValidator.calculateWorkingDays(saturday, saturday.plusDays(1)));
    }

    @Test
    public void testCalculateWorkingDays_NullDates_ReturnsZero() {
        assertEquals(0, LeaveRequestValidator.calculateWorkingDays(null, LocalDate.now()));
        assertEquals(0, LeaveRequestValidator.calculateWorkingDays(LocalDate.now(), null));
    }

    @Test
    public void testCalculateWorkingDays_EndBeforeStart_ReturnsZero() {
        LocalDate today = LocalDate.now();
        assertEquals(0, LeaveRequestValidator.calculateWorkingDays(today, today.minusDays(1)));
    }

    // validateEmployeeId

    @Test
    public void testValidateEmployeeId_ValidId_ReturnsValid() {
        assertTrue(LeaveRequestValidator.validateEmployeeId("10001").isValid());
    }

    @Test
    public void testValidateEmployeeId_NullOrBlank_HasError() {
        assertFalse(LeaveRequestValidator.validateEmployeeId(null).isValid());
        assertFalse(LeaveRequestValidator.validateEmployeeId("  ").isValid());
    }

    @Test
    public void testValidateEmployeeId_ZeroOrNegative_HasError() {
        assertFalse(LeaveRequestValidator.validateEmployeeId("0").isValid());
        assertFalse(LeaveRequestValidator.validateEmployeeId("-5").isValid());
    }

    @Test
    public void testValidateEmployeeId_NonNumeric_HasError() {
        ValidationResult r = LeaveRequestValidator.validateEmployeeId("abc");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("valid number"));
    }

    // validateAttachment

    @Test
    public void testValidateAttachment_NullOrBlank_ReturnsValid() {
        assertTrue(LeaveRequestValidator.validateAttachment(null).isValid());
        assertTrue(LeaveRequestValidator.validateAttachment("  ").isValid());
    }

    @Test
    public void testValidateAttachment_AllowedExtensions_ReturnsValid() {
        for (String name : new String[]{"doc.pdf", "img.JPG", "photo.jpeg", "scan.png",
                "letter.doc", "form.docx"}) {
            assertTrue(LeaveRequestValidator.validateAttachment(name).isValid(), name);
        }
    }

    @Test
    public void testValidateAttachment_DisallowedExtension_HasError() {
        ValidationResult r = LeaveRequestValidator.validateAttachment("malware.exe");
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("Invalid file type"));
    }

    @Test
    public void testValidateAttachment_TooLongName_HasError() {
        String name = "a".repeat(252) + ".pdf";
        ValidationResult r = LeaveRequestValidator.validateAttachment(name);
        assertFalse(r.isValid());
        assertTrue(r.getErrorMessage().contains("too long"));
    }

    // ValidationResult container behavior

    @Test
    public void testValidationResult_AddError_MakesInvalid() {
        ValidationResult r = new ValidationResult();
        assertTrue(r.isValid());
        r.addError("boom");
        assertFalse(r.isValid());
        assertEquals("boom", r.getErrorMessage());
    }

    @Test
    public void testValidationResult_EmptyMessages_ReturnEmptyStrings() {
        ValidationResult r = new ValidationResult();
        assertEquals("", r.getErrorMessage());
        assertEquals("", r.getWarningMessage());
    }

    @Test
    public void testValidationResult_MultipleErrors_JoinedWithNewlines() {
        ValidationResult r = new ValidationResult();
        r.addError("first");
        r.addError("second");
        assertEquals("first\nsecond", r.getErrorMessage());
    }

    @Test
    public void testValidationResult_WarningsDoNotInvalidate() {
        ValidationResult r = new ValidationResult();
        r.addWarning("heads up");
        assertTrue(r.isValid());
        assertEquals("heads up", r.getWarningMessage());
    }
}
