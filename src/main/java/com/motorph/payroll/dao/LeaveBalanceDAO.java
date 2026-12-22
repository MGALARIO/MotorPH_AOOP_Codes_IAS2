package com.motorph.payroll.dao;

import com.motorph.payroll.model.leave.LeaveBalance;
import com.motorph.payroll.model.leave.LeaveType;

import java.util.Optional;

/**
 * DAO interface for leave balance data access.
 *
 * <p>Introduced to remove the last direct {@code MySQLDatabaseConnection}
 * dependency from {@link com.motorph.payroll.service.LeaveManagementService},
 * which previously ran raw JDBC for leave balance lookups and updates
 * alongside (but separately from) its use of {@link LeaveRequestDAO} for
 * leave requests &mdash; the "hybrid" pattern noted as an open inconsistency
 * in the Milestone 1 Design Log.
 */
public interface LeaveBalanceDAO {

    /**
     * Returns the stored balance for an employee/leave type/year, or a
     * default balance (using {@code leaveType.getDefaultDays()}) if no
     * row exists yet or the lookup fails.
     */
    Optional<LeaveBalance> findBalance(String employeeId, LeaveType leaveType, int year);

    /** Persists the used-days figure of an already-loaded balance. */
    void save(LeaveBalance balance);
}
