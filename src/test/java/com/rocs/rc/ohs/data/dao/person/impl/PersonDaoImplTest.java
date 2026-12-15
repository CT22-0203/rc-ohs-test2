package com.rocs.rc.ohs.data.dao.person.impl;

import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.data.connection.ConnectionHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests the {@link PersonDaoImpl} class without a real database.
 */
class PersonDaoImplTest {

    private static final String JOWAN_ID =
            "f04cac48-889d-4a62-9a2b-a274406ece20";

    private MockedStatic<ConnectionHelper> connectionHelper;

    private PreparedStatement statement;

    private ResultSet resultSet;

    private PersonDaoImpl dao;

    @BeforeEach
    void setUp() throws SQLException {
        Connection connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        resultSet = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);

        connectionHelper = mockStatic(ConnectionHelper.class);
        connectionHelper.when(ConnectionHelper::getConnection)
                .thenReturn(connection);

        dao = new PersonDaoImpl();
    }

    @AfterEach
    void tearDown() {
        connectionHelper.close();
    }

    /**
     * Test find patient by name.
     * @throws SQLException
     */
    @Test
    void testFindPatient() throws SQLException {
        when(resultSet.next()).thenReturn(true, false);
        when(resultSet.getString("id")).thenReturn(JOWAN_ID);
        when(resultSet.getString("first_name")).thenReturn("Jowan");
        when(resultSet.getString("last_name")).thenReturn("Quirona");

        List<Person> result = dao.findPatientsByName("Jowan", "Quirona");

        verify(statement).setString(1, "Jowan");
        verify(statement).setString(2, "Quirona");
        assertEquals(JOWAN_ID, result.get(0).getId());
    }
}
