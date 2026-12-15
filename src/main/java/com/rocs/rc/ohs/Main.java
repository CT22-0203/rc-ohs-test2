package com.rocs.rc.ohs;

import com.rocs.rc.ohs.app.facade.consultation.ConsultationFacade;
import com.rocs.rc.ohs.app.facade.consultation.impl.ConsultationFacadeImpl;
import com.rocs.rc.ohs.app.facade.login.LoginFacade;
import com.rocs.rc.ohs.app.facade.login.impl.LoginFacadeImpl;
import com.rocs.rc.ohs.app.facade.medicalrecord.MedicalRecordFacade;
import com.rocs.rc.ohs.app.facade.medicalrecord.impl.MedicalRecordFacadeImpl;
import com.rocs.rc.ohs.app.facade.person.PersonFacade;
import com.rocs.rc.ohs.app.facade.person.impl.PersonFacadeImpl;
import com.rocs.rc.ohs.app.model.consultation.Consultation;
import com.rocs.rc.ohs.app.model.enums.recordtype.RecordType;
import com.rocs.rc.ohs.app.model.login.Login;
import com.rocs.rc.ohs.app.model.medicalrecord.MedicalRecord;
import com.rocs.rc.ohs.app.model.medicine.MedicineStock;
import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.app.model.personnel.Personnel;
import com.rocs.rc.ohs.app.model.prescription.Prescription;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * The main entry point of the clinic application.
 */
public final class Main {

    private static Scanner sc = new Scanner(System.in);

    private static LoginFacade loginFacade = new LoginFacadeImpl();

    private static MedicalRecordFacade medicalRecordFacade = new MedicalRecordFacadeImpl();

    private static PersonFacade personFacade = new PersonFacadeImpl();

    private static ConsultationFacade facade = new ConsultationFacadeImpl();

    /**
     * Prevents instantiation of this class.
     */
    private Main() {
    }

    /**
     * Runs the clinic application and logs in the user.
     *
     * @param args The command line arguments.
     */
    public static void main(String[] args) {

        System.out.println("Welcome to Clinic IS");
        System.out.println("--------------------------------------------------");
        System.out.println("MENU");
        System.out.println("[1] Login");
        System.out.println("[2] Forgot password");
        System.out.println("[x] Exit");
        System.out.println("--------------------------------------------------");

        while (true) {
            System.out.print("Choose: ");
            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1":
                    login();
                    break;
                case "2":
                    forgotPassword();
                    break;
                case "x":
                    System.out.println("Exiting system...");
                    System.exit(0);
                default:
                    System.out.println("Invalid choice");
                    break;
            }
        }
    }

    private static void login() {

        System.out.print("USERNAME: ");
        String username = sc.nextLine();

        System.out.print("PASSWORD: ");
        String password = sc.nextLine();

        if (username.isEmpty()) {
            System.out.println("Please enter username ");
            return;
        }

        if (password.isEmpty()) {
            System.out.println("Please enter password");
            return;
        }

        Login login = loginFacade.login(username, password);

        if (login == null) {
            System.out.println("Invalid username");
            return;
        }

        if (!password.equals(login.getPassword())) {
            System.out.println("Invalid password");
            return;

        }

        System.out.println("Login successful");

        mainMenu(username);

    }

    private static void forgotPassword() {

        System.out.print("EMAIL: ");
        String email = sc.nextLine().trim();

        if (email.isEmpty()) {
            System.out.println("Please enter email");
            return;
        }

        System.out.print("USERNAME: ");
        String username = sc.nextLine().trim();

        if (username.isEmpty()) {
            System.out.println("Please enter username");
            return;
        }

        System.out.print("NEW PASSWORD: ");
        String newPassword = sc.nextLine();
        if (newPassword.isEmpty()) {
            System.out.println("Please enter new password");
            return;
        }

        System.out.print("CONFIRM PASSWORD: ");
        String confirm = sc.nextLine();
        if (!newPassword.equals(confirm)) {
            System.out.println("Passwords do not match");
            return;
        }

        if (loginFacade.forgotPassword(email, username, newPassword)) {
            System.out.println("Password updated successfully");
        } else {
            System.out.println("Email and username do not match any account");
        }
    }

    private static void mainMenu(String username) {
        System.out.println("--------------------------------------------------");
        System.out.println("[1] Medical Records");
        System.out.println("[2] Consultation");
        System.out.println("[x] Logout");
        System.out.println("--------------------------------------------------");
        System.out.print("Choose: ");
        String choice = sc.nextLine().trim();

        switch (choice) {
            case "1":
                medicalRecordsMenu(username);
                break;
            case "2":
                consult(username);
                break;
            case "x":
                main(new String[]{});
                break;
            default:
                System.out.println("Invalid choice");
                break;
        }
    }

    private static void medicalRecordsMenu(String username) {
        System.out.println("--------------------------------------------------");
        System.out.println("[1] Update Medical Records");
        System.out.println("[0] Previous Menu");
        System.out.println("[x] Logout");
        System.out.println("--------------------------------------------------");
        System.out.print("Choose: ");
        String choice = sc.nextLine().trim();

        switch (choice) {
            case "1":
                updateMedicalRecord();
                break;
            case "0":
                mainMenu(username);
                break;
            case "x":
                main(new String[]{});
                break;
            default:
                System.out.println("Invalid choice");
                break;
        }
    }

    private static void updateMedicalRecord() {

        System.out.print("MEDICAL RECORD ID: ");
        String id = sc.nextLine();
        if (id.isBlank()) {
            System.out.println("Please enter medical record id");
            return;
        }

        System.out.print("MEDICAL CONDITION: ");
        String medicalConditions = sc.nextLine();

        System.out.print("ALLERGIES: ");
        String allergies = sc.nextLine();

        System.out.print("Save changes? (Yes/No): ");
        String choice = sc.nextLine();
        if (!choice.equalsIgnoreCase("Yes")) {
            System.out.println("Changes discarded. ");
            return;
        }

        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setId(id);
        medicalRecord.setMedicalConditions(medicalConditions);
        medicalRecord.setAllergies(allergies);

        if (medicalRecordFacade.updateMedicalRecord(medicalRecord)) {
            System.out.println("Medical record updated.");
        } else {
            System.out.println("No medical record found. ");
        }

    }

    private static void consult(String username) {

        Personnel staff;
        try {
            staff = loginFacade.findStaffByUsername(username);
        } catch (IllegalArgumentException ex) {
            System.out.println("Cannot start: " + ex.getMessage());
            return;
        }

        String choice = "";
        while (!"0".equals(choice)) {
            System.out.println("[1] Record a consultation");
            System.out.println("[0] Exit");
            System.out.print("Choose: ");
            choice = sc.nextLine().trim();
            if ("1".equals(choice)) {
                recordConsultation(staff);
            }
        }
    }

    private static void recordConsultation(Personnel staff) {

        List<Prescription> prescriptions = new ArrayList<>();
        try {

            System.out.print("\nFirst name: ");
            String firstName = sc.nextLine();

            System.out.print("Middle name (press Enter to skip): ");
            String middleName = sc.nextLine();

            System.out.print("Last name: ");
            String lastName = sc.nextLine();

            List<Person> patients = personFacade.findPatientsByName(
                    firstName, middleName, lastName);
            if (patients.isEmpty()) {
                System.out.println("No patient has that name.");
                return;
            }

            Person patient = patients.get(0);
            if (patients.size() > 1) {
                patient = choosePatient(patients);
            }

            RecordType recordType = readRecordType();

            System.out.print("Press Enter to use the current date and time.");
            sc.nextLine();
            LocalDateTime date = LocalDateTime.now();
            System.out.println("Date: " + date);

            System.out.print("Diagnosis: ");
            String diagnosis = sc.nextLine();

            System.out.print("Treatment plan: ");
            String treatment = sc.nextLine();

            System.out.print("\nAdd a prescription? (y/n): ");
            String answer = sc.nextLine();
            while ("y".equalsIgnoreCase(answer)) {
                System.out.print("Medicine name: ");
                String medicineName = sc.nextLine();
                MedicineStock stock = facade.findMedicineStockByName(medicineName);
                System.out.print("Dose: ");
                String dose = sc.nextLine();
                System.out.print("Frequency: ");
                String frequency = sc.nextLine();
                System.out.print("Quantity to dispense: ");
                int quantity = Integer.parseInt(sc.nextLine());

                Prescription prescription = new Prescription();
                prescription.setMedicineStock(stock);
                prescription.setDose(dose);
                prescription.setFrequency(frequency);
                prescription.setQuantityToDispense(quantity);
                prescriptions.add(prescription);

                System.out.print("\nAdd a prescription? (y/n): ");
                answer = sc.nextLine();
            }

            Consultation consultation = new Consultation();
            consultation.setPatient(patient);
            consultation.setStaff(staff);
            consultation.setRecordType(recordType);
            consultation.setConsultationDate(date);
            consultation.setDiagnosis(diagnosis);
            consultation.setTreatment(treatment);

            // TO-DO: Fix this to pass the consultation object including prescriptions
            Consultation saved = facade.saveConsultation(staff, patient,
                    recordType, date, diagnosis, treatment, prescriptions);

            if (saved == null) {
                System.out.println("Could not save the consultation.");
            } else {
                System.out.println("Consultation saved.");
            }

        } catch (IllegalArgumentException ex) {
            System.out.println("Invalid input: " + ex.getMessage());
        }
    }

    private static Person choosePatient(List<Person> patients)
            throws IllegalArgumentException {
        System.out.println("More than one patient has that name:");

        for (int i = 0; i < patients.size(); i++) {
            Person person = patients.get(i);
            System.out.println("[" + (i + 1) + "] "
                    + person.getFirstName() + " "
                    + person.getMiddleName() + " "
                    + person.getLastName()
                    + " (ID: " + person.getId() + ")");
        }

        System.out.print("Choose patient: ");
        int number = Integer.parseInt(sc.nextLine().trim());
        if (number < 1 || number > patients.size()) {
            throw new IllegalArgumentException(
                    "Choose a number from the list.");
        }
        return patients.get(number - 1);
    }

    private static RecordType readRecordType()
            throws IllegalArgumentException {

        System.out.print("Record type ([1] = Check-up, [2] = Follow-up): ");
        String choice = sc.nextLine().trim();

        if ("1".equals(choice)) {
            return RecordType.CHECK_UP;
        }
        if ("2".equals(choice)) {
            return RecordType.FOLLOW_UP;
        }
        throw new IllegalArgumentException("Record type must be 1 (Check-up) or 2 (Follow-up).");
    }

}
