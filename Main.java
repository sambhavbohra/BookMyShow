import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        ShowService showService = new ShowService();
        BookingService bookingService = new BookingService();
        PaymentService paymentService = new PaymentService();

        City mumbai = new City("C1", "Mumbai");
        Movie movie = new Movie("M1", "Inception", 148, "English", "Sci-Fi");

        Theater theater = new Theater("T1", "PVR Juhu", mumbai);
        Screen screen = new Screen("S1", "Screen 1", ScreenType.IMAX, theater);

        screen.addSeat(new Seat("SEAT1", "A", 1, SeatType.RECLINER, 500.0));
        screen.addSeat(new Seat("SEAT2", "A", 2, SeatType.RECLINER, 500.0));
        screen.addSeat(new Seat("SEAT3", "B", 1, SeatType.PREMIUM, 350.0));
        screen.addSeat(new Seat("SEAT4", "B", 2, SeatType.PREMIUM, 350.0));
        screen.addSeat(new Seat("SEAT5", "C", 1, SeatType.REGULAR, 200.0));

        theater.addScreen(screen);

        showService.addMovie(movie);
        showService.addTheater(theater);

        LocalDateTime showTime = LocalDateTime.now().plusHours(3);
        Show show = showService.scheduleShow(movie, screen, showTime);

        Customer alice = new Customer("U1", "Alice", "alice@email.com", "9999999999");
        Customer bob = new Customer("U2", "Bob", "bob@email.com", "8888888888");

        System.out.println("--- Step 1 — view available shows ---");
        List<Show> shows = showService.getShowsForMovieInCity(movie, mumbai);
        for (Show s : shows) {
            System.out.println("Title: " + s.getMovie().getTitle() + ", Start Time: " + s.getStartTime());
        }

        System.out.println("--- Step 2 — view available seats ---");
        List<Seat> availableSeats = showService.getAvailableSeatsForShow(show);
        for (Seat seat : availableSeats) {
            System.out.println("Row: " + seat.getRow() + ", Seat Number: " + seat.getSeatNumber() + ", Type: "
                    + seat.getSeatType() + ", Price: Rs." + seat.getPrice());
        }

        System.out.println("--- Step 3 — Alice books two seats ---");
        List<Seat> aliceSeats = new ArrayList<>();
        for (Seat seat : screen.getSeats()) {
            if (seat.getId().equals("SEAT1") || seat.getId().equals("SEAT2")) {
                aliceSeats.add(seat);
            }
        }
        Booking aliceBooking = bookingService.lockSeats(show, aliceSeats, alice);
        System.out
                .println("Booking id: " + aliceBooking.getId() + ", Total amount: Rs." + aliceBooking.getTotalAmount());
        UPIPayment upiPayment = new UPIPayment("alice@upi");
        bookingService.confirmBooking(aliceBooking, upiPayment);
        System.out.println("Alice's booking confirmed.");

        System.out.println("--- Step 4 — concurrent booking attempt (Bob tries the same seats) ---");
        try {
            bookingService.lockSeats(show, aliceSeats, bob);
        } catch (SeatsUnavailableException e) {
            System.out.println("Caught expected error: " + e.getMessage());
        }

        System.out.println("--- Step 5 — Bob books a different seat ---");
        List<Seat> bobSeats = new ArrayList<>();
        for (Seat seat : screen.getSeats()) {
            if (seat.getId().equals("SEAT3")) {
                bobSeats.add(seat);
            }
        }
        Booking bobBooking = bookingService.lockSeats(show, bobSeats, bob);
        CardPayment cardPayment = new CardPayment("4242");
        bookingService.confirmBooking(bobBooking, cardPayment);
        System.out.println("Bob's booking confirmed.");

        System.out.println("--- Step 6 — Alice cancels her booking ---");
        bookingService.cancelBooking(aliceBooking);
        System.out.println("Alice cancelled. Seats should be available again.");

        System.out.println("--- Step 7 — verify seats released ---");
        List<Seat> newlyAvailableSeats = showService.getAvailableSeatsForShow(show);
        for (Seat seat : newlyAvailableSeats) {
            System.out.println("Row: " + seat.getRow() + ", Seat Number: " + seat.getSeatNumber() + ", Type: "
                    + seat.getSeatType() + ", Price: Rs." + seat.getPrice());
        }

        System.out.println("--- Step 8 — test invalid operation ---");
        try {
            bookingService.cancelBooking(aliceBooking);
        } catch (InvalidOperationException e) {
            System.out.println("Caught: " + e.getMessage());
        }

        System.out.println("--- Step 9 — wallet payment with insufficient funds ---");
        WalletPayment walletPayment = new WalletPayment("wallet1", 100.0);
        List<Seat> walletSeats = new ArrayList<>();
        for (Seat seat : screen.getSeats()) {
            if (seat.getId().equals("SEAT1")) {
                walletSeats.add(seat);
            }
        }
        Booking walletBooking = bookingService.lockSeats(show, walletSeats, bob);
        try {
            bookingService.confirmBooking(walletBooking, walletPayment);
        } catch (PaymentFailedException e) {
            System.out.println("Caught: payment failed as expected.");
        }

        List<Seat> finalAvailableSeats = showService.getAvailableSeatsForShow(show);
        boolean seat1Available = false;
        for (Seat seat : finalAvailableSeats) {
            if (seat.getId().equals("SEAT1")) {
                seat1Available = true;
            }
        }

        if (seat1Available) {
            System.out.println("Verify SEAT1 is released back to AVAILABLE.");
            System.out.println("SEAT1 available: " + seat1Available);
        }
    }
}
