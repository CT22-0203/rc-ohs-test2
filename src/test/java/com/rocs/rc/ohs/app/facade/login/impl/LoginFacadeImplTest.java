package com.rocs.rc.ohs.app.facade.login.impl;

import com.rocs.rc.ohs.app.model.login.Login;
import com.rocs.rc.ohs.app.model.personnel.Personnel;
import com.rocs.rc.ohs.data.dao.login.LoginDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests the {@link LoginFacadeImpl}.
 */
class LoginFacadeImplTest {

    private static final String EMAIL = "john.doe@example.com";

    private static final String USERNAME = "staff";

    private static final String NEW_PASSWORD = "NewPass123!";

    private static final String STAFF_ID =
            "b74de6ca-b83f-4c55-b896-9f517bbeac2f";

    private LoginDao loginDao;

    private LoginFacadeImpl loginFacade;

    /**
     * Creates the facade with a mocked DAO before each test.
     */
    @BeforeEach
    void setUp() {
        loginDao = Mockito.mock(LoginDao.class);
        loginFacade = new LoginFacadeImpl(loginDao);
    }

    /**
     * Login returns the account found by the DAO, or null when the DAO finds nothing.
     */
    @Test
    void testLoginSuccessful() {
        Login account = Mockito.mock(Login.class);
        when(loginDao.login(USERNAME)).thenReturn(account);
        when(loginDao.login("unknown")).thenReturn(null);

        assertSame(account, loginFacade.login(USERNAME, "anyPassword"));
        assertNull(loginFacade.login("unknown", "anyPassword"));
    }

    /**
     * Forgot password passes the details to the DAO and returns whatever the DAO reports.
     */
    @Test
    void testForgetPasswordSuccessful() throws Exception {
        when(loginDao.updatePassword(EMAIL, USERNAME, NEW_PASSWORD)).thenReturn(true);
        assertTrue(loginFacade.forgotPassword(EMAIL, USERNAME, NEW_PASSWORD));

        when(loginDao.updatePassword(EMAIL, "other", NEW_PASSWORD)).thenReturn(false);
        assertFalse(loginFacade.forgotPassword(EMAIL, "other", NEW_PASSWORD));
    }

    /**
     * Forgot password returns false for every missing value (null, empty, blank) and never reaches the DAO.
     */
    @Test
    void testForgetPassowrdFailure() {
        assertFalse(loginFacade.forgotPassword("", USERNAME,NEW_PASSWORD));
        assertFalse(loginFacade.forgotPassword(EMAIL, "", NEW_PASSWORD));
        assertFalse(loginFacade.forgotPassword(EMAIL, USERNAME,""));
        verifyNoInteractions(loginDao);
    }

    /**
     * Find staff returns the personnel of the account found by the DAO.
     */
    @Test
    void testFindStaff() {
        Personnel staff = new Personnel();
        staff.setId(STAFF_ID);
        when(loginDao.findStaffByUsername(USERNAME)).thenReturn(staff);

        assertEquals(STAFF_ID, loginFacade.findStaffByUsername(USERNAME).getId());
    }

    /**
     * Find staff fails when the account is not a staff or the username is blank.
     */
    @Test
    void testFindStaffFailure() {
        when(loginDao.findStaffByUsername("student")).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> loginFacade.findStaffByUsername("student"));
        assertThrows(IllegalArgumentException.class,
                () -> loginFacade.findStaffByUsername(" "));
    }
}
