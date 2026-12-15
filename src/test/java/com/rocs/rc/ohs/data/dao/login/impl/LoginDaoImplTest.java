package com.rocs.rc.ohs.data.dao.login.impl;

import com.rocs.rc.ohs.app.model.personnel.Personnel;
import com.rocs.rc.ohs.data.connection.ConnectionHelper;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests the {@link LoginDaoImpl} class.
 */
public class LoginDaoImplTest {

    private final LoginDaoImpl dao = new LoginDaoImpl();

    /**
     * Test update password with empty email.
     */
    @Test
    void updatePasswordEmptyEmail() {
        Connection connection = mock(Connection.class);

        try (MockedStatic<ConnectionHelper> helper = mockConnectionHelper(connection)) {
            assertFalse(dao.updatePassword(null,"staff","NewStaff@2026"));
            assertFalse(dao.updatePassword(" ", "staff","NewStaff@2026"));
            helper.verify(ConnectionHelper::getConnection, never());
        }
    }

    /**
     * Test update password with correct inputs.
     * @throws SQLException
     */
    @Test
    void testUpdatePasswordSuccessful() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement updatePassword = mockUpdatePassword(connection);
        when(updatePassword.executeUpdate()).thenReturn(1);

        try (MockedStatic<ConnectionHelper> helper = mockConnectionHelper(connection)) {
            assertTrue(dao.updatePassword("john.doe@example.com","staff", "NewStaff@2026"));
        }
        verify(updatePassword).setString(1, "NewStaff@2026");
        verify(updatePassword).setString(2, "staff");
        verify(updatePassword).setString(3, "john.doe@example.com");
    }

    /**
     * Test update password wrong parameters.
     * @throws SQLException
     */
    @Test
    void testUpdatePasswordMismatch() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement updatePassword = mockUpdatePassword(connection);
        when(updatePassword.executeUpdate()).thenReturn(0);

        try (MockedStatic<ConnectionHelper> helper = mockConnectionHelper(connection)) {
            assertFalse(dao.updatePassword("john.doe@example.com", "staff","NewStaff@2026"));
        }
    }

    /**
     * Test find staff by username.
     * @throws SQLException
     */
    @Test
    void testFindStaff() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet resultSet = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true);
        when(resultSet.getString("id"))
                .thenReturn("b74de6ca-b83f-4c55-b896-9f517bbeac2f");

        try (MockedStatic<ConnectionHelper> helper = mockConnectionHelper(connection)) {
            Personnel result = dao.findStaffByUsername("staff");

            assertEquals("b74de6ca-b83f-4c55-b896-9f517bbeac2f",
                    result.getId());
        }
        verify(statement).setString(1, "staff");
    }

    /**
     * Test find staff of an account that is not a staff.
     * @throws SQLException
     */
    @Test
    void testFindStaffNotFound() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet resultSet = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        try (MockedStatic<ConnectionHelper> helper = mockConnectionHelper(connection)) {
            assertNull(dao.findStaffByUsername("student"));
        }
    }

    private PreparedStatement mockUpdatePassword(Connection connection) throws SQLException {
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(startsWith("update login set password"))).thenReturn(statement);
        return statement;
    }

    private MockedStatic<ConnectionHelper> mockConnectionHelper(Connection connection) {
        MockedStatic<ConnectionHelper> helper = mockStatic(ConnectionHelper.class);
        helper.when(ConnectionHelper::getConnection).thenReturn(connection);
        return helper;
    }
}
