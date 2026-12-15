package com.rocs.rc.ohs.app.facade.person.impl;

import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.data.dao.person.PersonDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests the {@link PersonFacadeImpl} class without a real database.
 */
class PersonFacadeImplTest {

    private static final String JOWAN_ID =
            "f04cac48-889d-4a62-9a2b-a274406ece20";

    private static final String OTHER_ID =
            "6e00132d-76c0-4c86-82c2-53ba0211aaf0";

    private PersonDao personDao;

    private PersonFacadeImpl facade;

    @BeforeEach
    void setUp() {
        personDao = mock(PersonDao.class);

        facade = new PersonFacadeImpl(personDao);
    }

    /**
     * Test find patient by first, middle and last name.
     */
    @Test
    void testFindPatient() {
        Person person = newPerson(JOWAN_ID, "Carl");
        when(personDao.findPatientsByName("Jowan", "Quirona"))
                .thenReturn(List.of(person));

        List<Person> patients =
                facade.findPatientsByName("Jowan", "Carl", "Quirona");

        assertEquals(1, patients.size());
        assertEquals(JOWAN_ID, patients.get(0).getId());
    }

    /**
     * Test find patients with the same name returns all of them.
     */
    @Test
    void testFindSameName() {
        when(personDao.findPatientsByName("Jowan", "Quirona"))
                .thenReturn(List.of(newPerson(JOWAN_ID, "Carl"),
                        newPerson(OTHER_ID, "Carl")));

        List<Person> patients =
                facade.findPatientsByName("Jowan", "", "Quirona");

        assertEquals(2, patients.size());
    }

    /**
     * Test the middle name narrows down the patients.
     */
    @Test
    void testFindWithMiddleName() {
        when(personDao.findPatientsByName("Jowan", "Quirona"))
                .thenReturn(List.of(newPerson(JOWAN_ID, "Carl"),
                        newPerson(OTHER_ID, "Reyes")));

        List<Person> patients =
                facade.findPatientsByName("Jowan", "Carl", "Quirona");

        assertEquals(1, patients.size());
        assertEquals(JOWAN_ID, patients.get(0).getId());
    }

    /**
     * Test find patient with an unknown name.
     */
    @Test
    void testFindUnknown() {
        when(personDao.findPatientsByName("Maria", "Santos"))
                .thenReturn(List.of());

        assertTrue(facade.findPatientsByName("Maria", "", "Santos")
                .isEmpty());
    }

    /**
     * Test find patient fails when the first or last name is missing.
     */
    @Test
    void testFindMissingName() {
        assertThrows(IllegalArgumentException.class,
                () -> facade.findPatientsByName(" ", "Carl", "Quirona"));
        assertThrows(IllegalArgumentException.class,
                () -> facade.findPatientsByName("Jowan", "Carl", null));
    }

    private Person newPerson(String id, String middleName) {
        Person person = new Person();
        person.setId(id);
        person.setMiddleName(middleName);
        return person;
    }
}
