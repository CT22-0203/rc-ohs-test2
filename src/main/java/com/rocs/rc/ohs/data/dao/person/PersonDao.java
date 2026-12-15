package com.rocs.rc.ohs.data.dao.person;

import com.rocs.rc.ohs.app.model.person.Person;

import java.util.List;

/**
 * Defines the data access operations for persons.
 */
public interface PersonDao {

    /**
     * Finds the persons with the given first and last name, so the staff
     * can pick the patient of a consultation by name.
     *
     * @param firstName The first name of the patient.
     * @param lastName The last name of the patient.
     * @return A list of the persons with that name.
     */
    List<Person> findPatientsByName(String firstName, String lastName);
}
