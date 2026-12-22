package com.motorph.payroll.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ValidationUtil.
 * Covers valid formats, null and empty inputs, malformed values,
 * digit count boundaries, and security inputs for all supported fields.
 */
public class ValidationUtilTest {

    // Email validation

    // Valid inputs

    @Test
    public void testIsValidEmail_StandardFormat_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidEmail("user@example.com"));
    }

    @Test
    public void testIsValidEmail_WithDotInLocalPart_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidEmail("john.doe@motorph.com"));
    }

    @Test
    public void testIsValidEmail_WithPlusTag_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidEmail("test+tag@gmail.com"));
    }

    @Test
    public void testIsValidEmail_WithSubdomain_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidEmail("user@mail.example.com"));
    }

    @Test
    public void testIsValidEmail_UppercaseChars_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidEmail("USER@EXAMPLE.COM"));
    }

    @Test
    public void testIsValidEmail_MinimumTwoCharTLD_ReturnsTrue() {
        // TLD of exactly 2 characters is the minimum
        assertTrue(ValidationUtil.isValidEmail("user@example.ph"));
    }

    @Test
    public void testIsValidEmail_LeadingTrailingWhitespace_ReturnsTrueAfterTrim() {
        // Implementation trims before matching
        assertTrue(ValidationUtil.isValidEmail("  user@example.com  "));
    }

    // Null and empty inputs

    @Test
    public void testIsValidEmail_Null_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail(null));
    }

    @Test
    public void testIsValidEmail_Empty_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail(""));
    }

    @Test
    public void testIsValidEmail_WhitespaceOnly_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("   "));
    }

    // Invalid formats

    @Test
    public void testIsValidEmail_NoAtSign_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("invalidemail.com"));
    }

    @Test
    public void testIsValidEmail_NoLocalPart_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("@example.com"));
    }

    @Test
    public void testIsValidEmail_NoDomainAfterAt_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("user@"));
    }

    @Test
    public void testIsValidEmail_DomainStartsWithDot_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("user@.com"));
    }

    @Test
    public void testIsValidEmail_NoTLD_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("user@domain"));
    }

    @Test
    public void testIsValidEmail_SingleCharTLD_ReturnsFalse() {
        // TLD must be at least 2 characters
        assertFalse(ValidationUtil.isValidEmail("user@example.c"));
    }

    @Test
    public void testIsValidEmail_DoubleAtSign_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("user@@example.com"));
    }

    // Security inputs

    @Test
    public void testIsValidEmail_SQLInjectionAttempt_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("'; DROP TABLE employees; --"));
    }

    @Test
    public void testIsValidEmail_XSSAttempt_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidEmail("<script>alert('xss')</script>"));
    }

    // SSS number validation (XX-XXXXXXX-X)

    // Valid inputs

    @Test
    public void testIsValidSSS_ValidFormat_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidSSS("34-1234567-8"));
    }

    @Test
    public void testIsValidSSS_AllZeros_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidSSS("00-0000000-0"));
    }

    @Test
    public void testIsValidSSS_LeadingTrailingWhitespace_ReturnsTrueAfterTrim() {
        assertTrue(ValidationUtil.isValidSSS("  34-1234567-8  "));
    }

    // Null and empty inputs (field is optional, so both return true)

    @Test
    public void testIsValidSSS_Null_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidSSS(null));
    }

    @Test
    public void testIsValidSSS_Empty_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidSSS(""));
    }

    // First segment must be exactly 2 digits

    @Test
    public void testIsValidSSS_FirstSegmentOneDigit_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("3-1234567-8"));
    }

    @Test
    public void testIsValidSSS_FirstSegmentThreeDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("340-1234567-8"));
    }

    // Middle segment must be exactly 7 digits

    @Test
    public void testIsValidSSS_MiddleSegmentSixDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("34-123456-8"));
    }

    @Test
    public void testIsValidSSS_MiddleSegmentEightDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("34-12345678-8"));
    }

    // Last segment must be exactly 1 digit

    @Test
    public void testIsValidSSS_LastSegmentTwoDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("34-1234567-89"));
    }

    @Test
    public void testIsValidSSS_MissingLastSegment_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("34-1234567"));
    }

    // Invalid formats

    @Test
    public void testIsValidSSS_NoHyphens_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("3412345678"));
    }

    @Test
    public void testIsValidSSS_LettersInFirstSegment_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("AB-1234567-8"));
    }

    @Test
    public void testIsValidSSS_SpecialCharacterAppended_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidSSS("34-1234567-8@"));
    }

    // TIN validation (XXX-XXX-XXX-XXX)

    // Valid inputs

    @Test
    public void testIsValidTIN_ValidFormat_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidTIN("123-456-789-000"));
    }

    @Test
    public void testIsValidTIN_AllZeros_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidTIN("000-000-000-000"));
    }

    @Test
    public void testIsValidTIN_LeadingTrailingWhitespace_ReturnsTrueAfterTrim() {
        assertTrue(ValidationUtil.isValidTIN("  123-456-789-000  "));
    }

    // Null and empty inputs

    @Test
    public void testIsValidTIN_Null_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidTIN(null));
    }

    @Test
    public void testIsValidTIN_Empty_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidTIN(""));
    }

    // Each group must be exactly 3 digits

    @Test
    public void testIsValidTIN_FirstGroupTwoDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("12-456-789-000"));
    }

    @Test
    public void testIsValidTIN_FirstGroupFourDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("1234-456-789-000"));
    }

    @Test
    public void testIsValidTIN_LastGroupTwoDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("123-456-789-00"));
    }

    @Test
    public void testIsValidTIN_LastGroupFourDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("123-456-789-0000"));
    }

    // Invalid formats

    @Test
    public void testIsValidTIN_MissingLastGroup_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("123-456-789"));
    }

    @Test
    public void testIsValidTIN_NoHyphens_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("123456789000"));
    }

    @Test
    public void testIsValidTIN_LettersInGroup_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("ABC-456-789-000"));
    }

    @Test
    public void testIsValidTIN_SpecialCharacterAppended_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidTIN("123-456-789-000#"));
    }

    // Pag-IBIG validation (XXXX-XXXX-XXXX)

    // Valid inputs

    @Test
    public void testIsValidPagIBIG_ValidFormat_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPagIBIG("1234-5678-9012"));
    }

    @Test
    public void testIsValidPagIBIG_AllZeros_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPagIBIG("0000-0000-0000"));
    }

    @Test
    public void testIsValidPagIBIG_LeadingTrailingWhitespace_ReturnsTrueAfterTrim() {
        assertTrue(ValidationUtil.isValidPagIBIG("  1234-5678-9012  "));
    }

    // Null and empty inputs

    @Test
    public void testIsValidPagIBIG_Null_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPagIBIG(null));
    }

    @Test
    public void testIsValidPagIBIG_Empty_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPagIBIG(""));
    }

    // Each group must be exactly 4 digits

    @Test
    public void testIsValidPagIBIG_FirstGroupThreeDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("123-5678-9012"));
    }

    @Test
    public void testIsValidPagIBIG_FirstGroupFiveDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("12345-5678-9012"));
    }

    @Test
    public void testIsValidPagIBIG_LastGroupThreeDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("1234-5678-901"));
    }

    @Test
    public void testIsValidPagIBIG_LastGroupFiveDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("1234-5678-90123"));
    }

    // Invalid formats

    @Test
    public void testIsValidPagIBIG_MissingLastGroup_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("1234-5678"));
    }

    @Test
    public void testIsValidPagIBIG_NoHyphens_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("123456789012"));
    }

    @Test
    public void testIsValidPagIBIG_LettersInGroup_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("ABCD-5678-9012"));
    }

    @Test
    public void testIsValidPagIBIG_SpecialCharacterAppended_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPagIBIG("1234-5678-9012$"));
    }

    // PhilHealth validation (XX-XXXXXXXXX-X)

    // Valid inputs

    @Test
    public void testIsValidPhilHealth_ValidFormat_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPhilHealth("12-345678901-2"));
    }

    @Test
    public void testIsValidPhilHealth_AllZeros_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPhilHealth("00-000000000-0"));
    }

    @Test
    public void testIsValidPhilHealth_LeadingTrailingWhitespace_ReturnsTrueAfterTrim() {
        assertTrue(ValidationUtil.isValidPhilHealth("  12-345678901-2  "));
    }

    // Null and empty inputs

    @Test
    public void testIsValidPhilHealth_Null_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPhilHealth(null));
    }

    @Test
    public void testIsValidPhilHealth_Empty_ReturnsTrue() {
        assertTrue(ValidationUtil.isValidPhilHealth(""));
    }

    // First segment must be exactly 2 digits

    @Test
    public void testIsValidPhilHealth_FirstSegmentOneDigit_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("1-345678901-2"));
    }

    @Test
    public void testIsValidPhilHealth_FirstSegmentThreeDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("123-345678901-2"));
    }

    // Middle segment must be exactly 9 digits

    @Test
    public void testIsValidPhilHealth_MiddleSegmentEightDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("12-34567890-2"));
    }

    @Test
    public void testIsValidPhilHealth_MiddleSegmentTenDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("12-3456789012-2"));
    }

    // Last segment must be exactly 1 digit

    @Test
    public void testIsValidPhilHealth_LastSegmentTwoDigits_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("12-345678901-23"));
    }

    @Test
    public void testIsValidPhilHealth_MissingLastSegment_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("12-345678901"));
    }

    // Invalid formats

    @Test
    public void testIsValidPhilHealth_NoHyphens_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("123456789012"));
    }

    @Test
    public void testIsValidPhilHealth_LettersInFirstSegment_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("AB-345678901-2"));
    }

    @Test
    public void testIsValidPhilHealth_SpecialCharacterAppended_ReturnsFalse() {
        assertFalse(ValidationUtil.isValidPhilHealth("12-345678901-2%"));
    }

    // Error messages

    @Test
    public void testGetEmailErrorMessage_NotNullAndContainsKeyword() {
        String msg = ValidationUtil.getEmailErrorMessage();
        assertNotNull(msg);
        assertFalse(msg.isBlank());
        assertTrue(msg.toLowerCase().contains("email"));
    }

    @Test
    public void testGetSSSErrorMessage_ContainsFormatHint() {
        String msg = ValidationUtil.getSSSErrorMessage();
        assertNotNull(msg);
        assertTrue(msg.contains("SSS"));
        assertTrue(msg.contains("XX-XXXXXXX-X"));
    }

    @Test
    public void testGetTINErrorMessage_ContainsFormatHint() {
        String msg = ValidationUtil.getTINErrorMessage();
        assertNotNull(msg);
        assertTrue(msg.contains("TIN"));
        assertTrue(msg.contains("XXX-XXX-XXX-XXX"));
    }

    @Test
    public void testGetPagIBIGErrorMessage_ContainsFormatHint() {
        String msg = ValidationUtil.getPagIBIGErrorMessage();
        assertNotNull(msg);
        assertTrue(msg.contains("Pag-IBIG"));
        assertTrue(msg.contains("XXXX-XXXX-XXXX"));
    }

    @Test
    public void testGetPhilHealthErrorMessage_ContainsFormatHint() {
        String msg = ValidationUtil.getPhilHealthErrorMessage();
        assertNotNull(msg);
        assertTrue(msg.contains("PhilHealth"));
        assertTrue(msg.contains("XX-XXXXXXXXX-X"));
    }

    // Null safety

    @Test
    public void testAllValidationMethods_NullInput_NeverThrowsNullPointerException() {
        // Null must not cause NullPointerException on any method
        assertDoesNotThrow(() -> ValidationUtil.isValidEmail(null));
        assertDoesNotThrow(() -> ValidationUtil.isValidSSS(null));
        assertDoesNotThrow(() -> ValidationUtil.isValidTIN(null));
        assertDoesNotThrow(() -> ValidationUtil.isValidPagIBIG(null));
        assertDoesNotThrow(() -> ValidationUtil.isValidPhilHealth(null));
    }

    @Test
    public void testOptionalIDFields_NullInput_ReturnTrue_RequiredEmail_ReturnFalse() {
        // Government IDs are optional → null returns true
        assertTrue(ValidationUtil.isValidSSS(null));
        assertTrue(ValidationUtil.isValidTIN(null));
        assertTrue(ValidationUtil.isValidPagIBIG(null));
        assertTrue(ValidationUtil.isValidPhilHealth(null));
        // Email is required → null returns false
        assertFalse(ValidationUtil.isValidEmail(null));
    }
}
