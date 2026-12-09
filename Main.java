import java.util.*;
import java.util.stream.*;
import java.util.function.*;
import java.util.concurrent.*;
import java.time.*;
import java.time.format.*;

public class Main {

    record Doctor(int id, String name, String specialization, int fee) {}
    record Patient(int id, String name) {}
    record Appointment(int id, String patient, String doctor,
                       LocalDate date, LocalTime time, int fee, String status) {}

    sealed interface Result permits Success, Failure {}
    record Success(Appointment a) implements Result {}
    record Failure(String msg) implements Result {}

    static Scanner sc = new Scanner(System.in);
    static int id = 5001;
    static List<Doctor> doctors = List.of(
        new Doctor(101, "Dr. Amit", "Cardiologist", 800),
        new Doctor(102, "Dr. Priya", "Dermatologist", 600),
        new Doctor(103, "Dr. Rahul", "Neurologist", 1000),
        new Doctor(104, "Dr. Neha", "Dentist", 500),
        new Doctor(105, "Dr. Karan", "Orthopedic", 700)
    );
    static Map<Integer, Patient> patients = Map.of(
        201, new Patient(201, "Rahul"),
        202, new Patient(202, "Priya"),
        203, new Patient(203, "Aman"),
        204, new Patient(204, "Neha"),
        205, new Patient(205, "Karan")
    );
    static List<Appointment> appointments = new ArrayList<>();
    static String input(String msg) {
        System.out.print(msg);
        return sc.nextLine().strip();
    }
    static void displayDoctors() {
        Consumer<Doctor> c = System.out::println;
        doctors.forEach(c);
    }

    static void searchDoctor() {
        String s = input("Enter Specialization: ");

        var list = doctors.stream()
            .filter(d -> d.specialization().equalsIgnoreCase(s))
            .toList();

        if (list.isEmpty())
            System.out.println("Doctor not found");
        else
            list.forEach(System.out::println);
    }

    static void searchPatient() {
        int pid = Integer.parseInt(input("Enter Patient ID: "));

        Optional.ofNullable(patients.get(pid))
            .ifPresentOrElse(System.out::println,
                () -> System.out.println("Patient not found"));
    }

    static void filterDoctors() {
        Predicate<Doctor> p = d -> d.fee() > 600;
        doctors.stream().filter(p).forEach(System.out::println);
    }

    static void sortDoctors() {
        Function<Doctor, Integer> f = d -> d.fee();

        doctors.stream()
            .sorted(Comparator.comparing(f))
            .forEach(System.out::println);
    }
    static void book() {
        int pid = Integer.parseInt(input("Enter Patient ID: "));
        int did = Integer.parseInt(input("Enter Doctor ID: "));

        var p = Optional.ofNullable(patients.get(pid));
        var d = doctors.stream()
            .filter(x -> x.id() == did).findFirst();

        if (p.isEmpty() || d.isEmpty()) {
            System.out.println("Invalid Patient or Doctor ID");
            return;
        }

        String ds = input("Enter Date (yyyy-MM-dd): ");
        String ts = input("Enter Time (HH:mm): ");

        if (ds.isBlank() || ts.isBlank()) {
            System.out.println("Date and time required");
            return;
        }

        LocalDate date = LocalDate.parse(ds);
        LocalTime time = LocalTime.parse(ts);

        Doctor doc = d.get();
        Patient pat = p.get();

        boolean duplicate = appointments.stream().anyMatch(a ->
            a.doctor().equals(doc.name()) &&
            a.date().equals(date) &&
            a.time().equals(time) &&
            a.status().equals("BOOKED"));

        Result result;

        if (duplicate) {
            result = new Failure("Slot already booked");
        } else {
            result = new Success(new Appointment(
                id++, pat.name(), doc.name(),
                date, time, doc.fee(), "BOOKED"));
        }

        String msg = switch (result) {
            case Success s -> {
                appointments.add(s.a());
                print(s.a());
                yield "Appointment booked successfully!";
            }
            case Failure f -> f.msg();
        };

        System.out.println(msg);
    }

    static void print(Appointment a) {
        System.out.println("\n===== APPOINTMENT =====");
        System.out.println("Appointment ID: " + a.id());
        System.out.println("Patient Name: " + a.patient());
        System.out.println("Doctor Name: " + a.doctor());
        System.out.println("Date: " + a.date().format(
            DateTimeFormatter.ofPattern("dd-MM-yyyy")));
        System.out.println("Time: " + a.time().format(
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)));
        System.out.println("Fee: Rs." + a.fee());
        System.out.println("Status: " + a.status());
    }

    static void displayAppointments() {
        if (appointments.isEmpty())
            System.out.println("No appointments found");
        else
            appointments.forEach(Main::print);
    }

    static void searchAppointment() {
        int aid = Integer.parseInt(input("Enter Appointment ID: "));

        appointments.stream()
            .filter(a -> a.id() == aid)
            .findFirst()
            .ifPresentOrElse(Main::print,
                () -> System.out.println("Appointment not found"));
    }

    static void cancel() {
        int aid = Integer.parseInt(input("Enter Appointment ID: "));

        for (int i = 0; i < appointments.size(); i++) {
            var a = appointments.get(i);

            if (a.id() == aid) {
                if (a.status().equals("CANCELLED")) {
                    System.out.println("Already cancelled");
                    return;
                }

                appointments.set(i, new Appointment(
                    a.id(), a.patient(), a.doctor(),
                    a.date(), a.time(), a.fee(), "CANCELLED"));

                System.out.println("Appointment cancelled");
                return;
            }
        }

        System.out.println("Appointment not found");
    }

    static void today() {
        Supplier<LocalDate> s = LocalDate::now;
        LocalDate date = s.get();

        var list = appointments.stream()
            .filter(a -> a.date().equals(date))
            .toList();

        if (list.isEmpty())
            System.out.println("No appointments for today");
        else
            list.forEach(Main::print);
    }

    static String stats(List<Appointment> list) {
        long booked = list.stream()
            .filter(a -> a.status().equals("BOOKED")).count();

        long cancelled = list.stream()
            .filter(a -> a.status().equals("CANCELLED")).count();

        return """
            Total Appointments: %d
            Booked Appointments: %d
            Cancelled Appointments: %d
            """.formatted(list.size(), booked, cancelled);
    }

    static int revenue(List<Appointment> list) {
        return list.stream()
            .filter(a -> a.status().equals("BOOKED"))
            .mapToInt(a -> a.fee())
            .sum();
    }
    static void doctorReport(List<Appointment> list) {
        var map = list.stream().collect(
            Collectors.groupingBy(
                Appointment::doctor, Collectors.counting()));

        System.out.println("Doctor Wise Appointments:");

        map.forEach((k, v) -> System.out.println(k + ": " + v));

        map.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .ifPresentOrElse(
                e -> System.out.println("Top Doctor: " + e.getKey()),
                () -> System.out.println("No appointments found"));
    }

    static void report() {
        System.out.println("===== HOSPITAL REPORT =====");
        System.out.print(stats(appointments));
        System.out.println("Total Revenue: Rs." + revenue(appointments));
        doctorReport(appointments);
        System.out.println("Report Generated Successfully!");
    }

    static void asyncReport() throws Exception {

        try (ExecutorService ex = Executors.newFixedThreadPool(2)) {

            var list = List.copyOf(appointments);

            Callable<String> task = () -> stats(list);
            Future<String> f = ex.submit(task);

            CompletableFuture<Integer> r =
                CompletableFuture.supplyAsync(() -> revenue(list), ex);

            String s = f.get();

            System.out.println("===== ASYNC REPORT =====");

            r.thenApply(x -> s + "Total Revenue: Rs." + x)
                .thenAccept(System.out::println)
                .join();

            doctorReport(list);
            System.out.println("Async Report Generated!");
        }
    }
    public static void main(String[] args) {
        while (true) {
            System.out.println("""
                
                ===== HOSPITAL APPOINTMENT MANAGEMENT =====
                1. Display All Doctors
                2. Search Doctor By Specialization
                3. Search Patient By ID
                4. Book Appointment
                5. Display All Appointments
                6. Search Appointment By ID
                7. Cancel Appointment
                8. Display Today's Appointments
                9. Generate Hospital Report
                10. Generate Async Report
                11. Exit
                12. Filter Doctors Above Rs.600
                13. Sort Doctors By Fee
                """);

            try {
                int choice = Integer.parseInt(input("Enter Choice: "));

                switch (choice) {
                    case 1 -> displayDoctors();
                    case 2 -> searchDoctor();
                    case 3 -> searchPatient();
                    case 4 -> book();
                    case 5 -> displayAppointments();
                    case 6 -> searchAppointment();
                    case 7 -> cancel();
                    case 8 -> today();
                    case 9 -> report();
                    case 10 -> asyncReport();
                    case 11 -> {
                        sc.close();
                        return;
                    }
                    case 12 -> filterDoctors();
                    case 13 -> sortDoctors();
                    default -> System.out.println("Invalid Choice");
                }

            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}
