package com.rocs.rc.ohs.app.facade.person;

import com.rocs.rc.ohs.app.model.person.Person;

import java.util.List;

/**
 * Defines the person operations of the clinic system.
 */
public interface PersonFacade {

    /**
     * Finds the patients with the given first, middle and last name, so
     * the staff can type the name of the patient instead of an ID.
     *
     * @param firstName The first name of the patient.
     * @param middleName The middle name of the patient. Leave it blank
     *        to search without the middle name.
     * @param lastName The last name of the patient.
     * @return The {@link Person} patients with that name. The list is
     *         empty if no patient has it, and has more than one patient
     *         if the name is shared.
     * @throws IllegalArgumentException If the first name or the last
     *         name is missing.
     */
    List<Person> findPatientsByName(String firstName, String middleName,
                                    String lastName)
            throws IllegalArgumentException;
}
