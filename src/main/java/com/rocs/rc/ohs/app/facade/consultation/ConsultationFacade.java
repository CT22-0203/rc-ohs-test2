package com.rocs.rc.ohs.app.facade.consultation;

import com.rocs.rc.ohs.app.model.consultation.Consultation;
import com.rocs.rc.ohs.app.model.enums.recordtype.RecordType;
import com.rocs.rc.ohs.app.model.medicine.MedicineStock;
import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.app.model.personnel.Personnel;
import com.rocs.rc.ohs.app.model.prescription.Prescription;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Defines the consultation operations of the clinic system.
 */
public interface ConsultationFacade {

    /**
     * Builds a consultation from the given values and saves it together
     * with its prescriptions. Everything is checked first, so nothing is
     * saved when a required value is missing.
     *
     * @param staff The staff who handles the consultation.
     * @param patient The patient of the consultation.
     * @param recordType The record type, check-up or follow-up.
     * @param consultationDate The date of the consultation.
     * @param diagnosis The diagnosis of the patient.
     * @param treatment The treatment plan of the patient.
     * @param prescriptions The prescriptions of the consultation.
     * @return The saved {@link Consultation} with its generated ID, or
     *         null if a required value is missing or it could not be
     *         saved.
     */
    Consultation saveConsultation(Personnel staff, Person patient,
                                  RecordType recordType,
                                  LocalDateTime consultationDate,
                                  String diagnosis, String treatment,
                                  List<Prescription> prescriptions);

    /**
     * Finds the stock of the medicine with the given name, the one that
     * expires first, so the staff can prescribe the medicine by name.
     *
     * @param medicineName The name of the medicine.
     * @return The {@link MedicineStock} of the medicine.
     * @throws IllegalArgumentException If the name is missing or no
     *         medicine has it.
     */
    MedicineStock findMedicineStockByName(String medicineName)
            throws IllegalArgumentException;
}
