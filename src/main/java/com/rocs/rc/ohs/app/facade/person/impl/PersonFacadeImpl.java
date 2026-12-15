package com.rocs.rc.ohs.app.facade.person.impl;

import com.rocs.rc.ohs.app.facade.person.PersonFacade;
import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.data.dao.person.PersonDao;
import com.rocs.rc.ohs.data.dao.person.impl.PersonDaoImpl;

import java.util.ArrayList;
import java.util.List;

/**
 * Implements the person operations of the clinic system.
 */
public class PersonFacadeImpl implements PersonFacade {

    private final PersonDao personDao;

    /**
     * Creates a facade that uses the default data access object.
     */
    public PersonFacadeImpl() {
        this(new PersonDaoImpl());
    }

    /**
     * Creates a facade that uses the given data access object.
     *
     * @param newPersonDao The DAO of the persons.
     */
    public PersonFacadeImpl(PersonDao newPersonDao) {
        this.personDao = newPersonDao;
    }

    @Override
    public List<Person> findPatientsByName(String firstName,
                                           String middleName, String lastName)
            throws IllegalArgumentException {
        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException("First name is required.");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Last name is required.");
        }
        String middle = middleName == null ? "" : middleName.trim();
        List<Person> matches = new ArrayList<>();
        for (Person person : personDao.findPatientsByName(
                firstName.trim(), lastName.trim())) {
            if (middle.isEmpty()
                    || middle.equalsIgnoreCase(person.getMiddleName())) {
                matches.add(person);
            }
        }
        return matches;
    }
}
