package com.rocs.rc.ohs.app.facade.consultation.impl;

import com.rocs.rc.ohs.app.facade.consultation.ConsultationFacade;
import com.rocs.rc.ohs.app.model.consultation.Consultation;
import com.rocs.rc.ohs.app.model.enums.recordtype.RecordType;
import com.rocs.rc.ohs.app.model.medicine.MedicineStock;
import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.app.model.personnel.Personnel;
import com.rocs.rc.ohs.app.model.prescription.Prescription;
import com.rocs.rc.ohs.data.dao.consultation.ConsultationDao;
import com.rocs.rc.ohs.data.dao.consultation.impl.ConsultationDaoImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Implements the consultation operations of the clinic system.
 */
public class ConsultationFacadeImpl implements ConsultationFacade {

    /** The data access object of the consultations. */
    private final ConsultationDao consultationDao;

    /**
     * Creates a facade that uses the default data access object.
     */
    public ConsultationFacadeImpl() {
        this(new ConsultationDaoImpl());
    }

    /**
     * Creates a facade that uses the given data access object.
     *
     * @param newConsultationDao The DAO of the consultations.
     */
    public ConsultationFacadeImpl(ConsultationDao newConsultationDao) {
        this.consultationDao = newConsultationDao;
    }

    @Override
    public Consultation saveConsultation(Personnel staff, Person patient,
                                         RecordType recordType,
                                         LocalDateTime consultationDate,
                                         String diagnosis, String treatment,
                                         List<Prescription> prescriptions) {
        List<Prescription> items = prescriptions == null
                ? new ArrayList<>() : prescriptions;
        Consultation saved = null;
        try {
            validateConsultation(staff, patient, recordType,
                    consultationDate, diagnosis, treatment);
            for (Prescription prescription : items) {
                validatePrescription(prescription);
            }

            Consultation consultation = new Consultation();
            consultation.setId(newId());
            consultation.setStaff(staff);
            consultation.setPatient(patient);
            consultation.setRecordType(recordType);
            consultation.setConsultationDate(consultationDate);
            consultation.setDiagnosis(diagnosis);
            consultation.setTreatment(treatment);
            consultationDao.add(consultation);
            for (Prescription prescription : items) {
                prescription.setId(newId());
                prescription.setConsultation(consultation);
                prescription.setPersonnel(staff);
                consultationDao.addPrescription(prescription);
            }
            saved = consultation;
        } catch (IllegalArgumentException ex) {
            System.out.println("Save consultation failed: " + ex.getMessage());
        }
        return saved;
    }

    @Override
    public MedicineStock findMedicineStockByName(String medicineName)
            throws IllegalArgumentException {
        if (isBlank(medicineName)) {
            throw new IllegalArgumentException("Medicine name is required.");
        }
        List<MedicineStock> stocks = consultationDao
                .findStocksByMedicineName(medicineName.trim());
        if (stocks.isEmpty()) {
            throw new IllegalArgumentException("No medicine has that name.");
        }
        return stocks.get(0);
    }

    private void validateConsultation(Personnel staff, Person patient,
                                      RecordType recordType,
                                      LocalDateTime consultationDate,
                                      String diagnosis, String treatment)
            throws IllegalArgumentException {
        if (patient == null || patient.getId() == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }

        if (staff == null || staff.getId() == null) {
            throw new IllegalArgumentException("Staff cannot be null.");
        }

        if (recordType == null) {
            throw new IllegalArgumentException(
                    "Record type cannot be null.");
        }

        if (consultationDate == null) {
            throw new IllegalArgumentException(
                    "Consultation date cannot be null.");
        }

        if (isBlank(diagnosis)) {
            throw new IllegalArgumentException("Diagnosis is required.");
        }

        if (isBlank(treatment)) {
            throw new IllegalArgumentException(
                    "Treatment plan is required.");
        }
    }

    private void validatePrescription(Prescription prescription)
            throws IllegalArgumentException {
        if (prescription == null) {
            throw new IllegalArgumentException(
                    "Prescription cannot be null.");
        }

        if (prescription.getMedicineStock() == null
                || prescription.getMedicineStock().getId() == null) {
            throw new IllegalArgumentException(
                    "Medicine stock cannot be null.");
        }

        if (isBlank(prescription.getDose())
                || isBlank(prescription.getFrequency())) {
            throw new IllegalArgumentException(
                    "Dose and frequency are required.");
        }

        if (prescription.getQuantityToDispense() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be above zero.");
        }
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private String newId() {
        return UUID.randomUUID().toString();
    }
}
