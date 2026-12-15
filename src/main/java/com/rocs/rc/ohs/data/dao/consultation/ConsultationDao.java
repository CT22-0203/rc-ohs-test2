package com.rocs.rc.ohs.data.dao.consultation;

import com.rocs.rc.ohs.app.model.consultation.Consultation;
import com.rocs.rc.ohs.app.model.medicine.MedicineStock;
import com.rocs.rc.ohs.app.model.prescription.Prescription;

import java.util.List;

/**
 * Defines the data access operations for consultations and their
 * prescriptions.
 */
public interface ConsultationDao {

    /**
     * Saves a new consultation.
     *
     * @param consultation The consultation to save. Its ID must be set.
     * @return The saved {@link Consultation}.
     */
    Consultation add(Consultation consultation);

    /**
     * Saves a new prescription of a consultation.
     *
     * @param prescription The prescription to save. Its ID must be set.
     * @return The saved {@link Prescription}.
     */
    Prescription addPrescription(Prescription prescription);

    /**
     * Finds the stocks of the medicine with the given name, the one that
     * expires first coming first, so it can be prescribed by name.
     *
     * @param medicineName The name of the medicine.
     * @return A list of the stocks of the medicine.
     */
    List<MedicineStock> findStocksByMedicineName(String medicineName);
}
