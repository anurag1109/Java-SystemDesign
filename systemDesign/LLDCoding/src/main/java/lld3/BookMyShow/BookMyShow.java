
import java.util.*;
import java.util.concurrent.*;

// ==========================================
// 1. ENUMS
// ==========================================

enum SeatType {
    REGULAR,
    PREMIUM,
    RECLINER
}

enum SeatStatus {
    AVAILABLE,
    LOCKED,
    BOOKED
}

enum BookingStatus {
    PENDING,
    CONFIRMED,
    FAILED,
    CANCELLED
}

enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    REFUNDED
}

// ==========================================
// 2. MODEL CLASSES
// ==========================================

class Movie {

    private String movieId;
    private String name;
    private String language;
    private int durationInMinutes;
    private String genre;

    public Movie(String movieId, String name,
            String language, int durationInMinutes,
            String genre) {

        this.movieId = movieId;
        this.name = name;
        this.language = language;
        this.durationInMinutes = durationInMinutes;
        this.genre = genre;
    }

    public String getMovieId() {
        return movieId;
    }

    public String getName() {
        return name;
    }

    public String getLanguage() {
        return language;
    }

    public int getDurationInMinutes() {
        return durationInMinutes;
    }

    public String getGenre() {
        return genre;
    }
}

class City {

    private String cityId;
    private String name;
    private List<Theatre> theatres;

    public City(String cityId, String name) {
        this.cityId = cityId;
        this.name = name;
        this.theatres = new ArrayList<>();
    }

    public void addTheatre(Theatre theatre) {
        theatres.add(theatre);
    }

    public String getCityId() {
        return cityId;
    }

    public String getName() {
        return name;
    }

    public List<Theatre> getTheatres() {
        return Collections.unmodifiableList(theatres);
    }
}

class Theatre {

    private String theatreId;
    private String name;
    private City city;
    private List<Screen> screens;

    public Theatre(String theatreId, String name, City city) {
        this.theatreId = theatreId;
        this.name = name;
        this.city = city;
        this.screens = new ArrayList<>();
    }

    public void addScreen(Screen screen) {
        screens.add(screen);
        screen.setTheatre(this);
    }

    public String getTheatreId() {
        return theatreId;
    }

    public String getName() {
        return name;
    }

    public City getCity() {
        return city;
    }

    public List<Screen> getScreens() {
        return Collections.unmodifiableList(screens);
    }
}

class Screen {

    private String screenId;
    private String name;
    private Theatre theatre;
    private List<Seat> seats;

    public Screen(String screenId, String name) {
        this.screenId = screenId;
        this.name = name;
        this.seats = new ArrayList<>();
    }

    public void addSeat(Seat seat) {
        seats.add(seat);
    }

    void setTheatre(Theatre theatre) {
        this.theatre = theatre;
    }

    public String getScreenId() {
        return screenId;
    }

    public String getName() {
        return name;
    }

    public Theatre getTheatre() {
        return theatre;
    }

    public List<Seat> getSeats() {
        return Collections.unmodifiableList(seats);
    }
}

class Seat {

    private String seatId;
    private String seatNumber;
    private SeatType seatType;

    public Seat(String seatId, String seatNumber,
            SeatType seatType) {

        this.seatId = seatId;
        this.seatNumber = seatNumber;
        this.seatType = seatType;
    }

    public String getSeatId() {
        return seatId;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public SeatType getSeatType() {
        return seatType;
    }
}

class ShowSeat {

    private Seat seat;
    private SeatStatus status;
    private double price;

    public ShowSeat(Seat seat, double price) {
        this.seat = seat;
        this.price = price;
        this.status = SeatStatus.AVAILABLE;
    }

    public Seat getSeat() {
        return seat;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public void setStatus(SeatStatus status) {
        this.status = status;
    }

    public double getPrice() {
        return price;
    }
}

class Show {

    private String showId;
    private Movie movie;
    private Screen screen;
    private LocalDateTime startTime;

    private Map<String, ShowSeat> showSeats;

    public Show(String showId, Movie movie,
            Screen screen, LocalDateTime startTime) {

        this.showId = showId;
        this.movie = movie;
        this.screen = screen;
        this.startTime = startTime;

        this.showSeats = new HashMap<>();

        // Every show gets its own seat availability.

        for (Seat seat : screen.getSeats()) {

            double price = getPriceBySeatType(seat.getSeatType());

            ShowSeat showSeat = new ShowSeat(seat, price);

            showSeats.put(seat.getSeatId(), showSeat);
        }
    }

    private double getPriceBySeatType(SeatType seatType) {

        switch (seatType) {
            case REGULAR:
                return 200;

            case PREMIUM:
                return 300;

            case RECLINER:
                return 450;

            default:
                throw new IllegalArgumentException("Invalid seat type");
        }
    }

    public String getShowId() {
        return showId;
    }

    public Movie getMovie() {
        return movie;
    }

    public Screen getScreen() {
        return screen;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public ShowSeat getShowSeat(String seatId) {
        return showSeats.get(seatId);
    }

    public Map<String, ShowSeat> getShowSeats() {
        return Collections.unmodifiableMap(showSeats);
    }
}

class User {

    private String userId;
    private String name;
    private String email;

    public User(String userId, String name, String email) {
        this.userId = userId;
        this.name = name;
        this.email = email;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}

class Payment {

    private String paymentId;
    private double amount;
    private PaymentStatus status;

    public Payment(String paymentId, double amount) {
        this.paymentId = paymentId;
        this.amount = amount;
        this.status = PaymentStatus.PENDING;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public double getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }
}

class Booking {

    private String bookingId;
    private User user;
    private Show show;
    private List<ShowSeat> bookedSeats;
    private double totalAmount;
    private BookingStatus status;
    private Payment payment;

    public Booking(String bookingId, User user,
            Show show, List<ShowSeat> bookedSeats,
            double totalAmount) {

        this.bookingId = bookingId;
        this.user = user;
        this.show = show;
        this.bookedSeats = new ArrayList<>(bookedSeats);
        this.totalAmount = totalAmount;
        this.status = BookingStatus.PENDING;
    }

    public String getBookingId() {
        return bookingId;
    }

    public User getUser() {
        return user;
    }

    public Show getShow() {
        return show;
    }

    public List<ShowSeat> getBookedSeats() {
        return Collections.unmodifiableList(bookedSeats);
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }
}

// ==========================================
// 3. PAYMENT SERVICE
// ==========================================

class PaymentService {

    private boolean paymentShouldSucceed;

    public PaymentService(boolean paymentShouldSucceed) {
        this.paymentShouldSucceed = paymentShouldSucceed;
    }

    public boolean processPayment(Payment payment) {

        System.out.println("Processing payment: "
                + payment.getAmount());

        if (paymentShouldSucceed) {
            payment.setStatus(PaymentStatus.SUCCESS);
            System.out.println("Payment successful");
            return true;
        }

        payment.setStatus(PaymentStatus.FAILED);
        System.out.println("Payment failed");

        return false;
    }

    public void refundPayment(Payment payment) {

        if (payment != null &&
                payment.getStatus() == PaymentStatus.SUCCESS) {

            payment.setStatus(PaymentStatus.REFUNDED);

            System.out.println("Payment refunded: "
                    + payment.getAmount());
        }
    }
}

// ==========================================
// 4. MOVIE SERVICE
// ==========================================

class MovieService {

    private List<Movie> movies;
    private List<Show> shows;

    public MovieService() {
        movies = new ArrayList<>();
        shows = new ArrayList<>();
    }

    public void addMovie(Movie movie) {
        movies.add(movie);
    }

    public void addShow(Show show) {
        shows.add(show);
    }

    public List<Movie> searchMovies(String keyword) {

        List<Movie> result = new ArrayList<>();

        for (Movie movie : movies) {

            if (movie.getName().toLowerCase()
                    .contains(keyword.toLowerCase())) {

                result.add(movie);
            }
        }

        return result;
    }

    public List<Show> getShows(String movieId, String cityName) {

        List<Show> result = new ArrayList<>();

        for (Show show : shows) {

            boolean sameMovie = show.getMovie().getMovieId().equals(movieId);

            boolean sameCity = show.getScreen().getTheatre()
                    .getCity().getName()
                    .equalsIgnoreCase(cityName);

            if (sameMovie && sameCity) {
                result.add(show);
            }
        }

        return result;
    }

    public void showAvailableSeats(Show show) {

        System.out.println("\nAvailable seats for "
                + show.getMovie().getName());

        for (ShowSeat showSeat : show.getShowSeats().values()) {

            System.out.println(
                    showSeat.getSeat().getSeatNumber()
                            + " | "
                            + showSeat.getSeat().getSeatType()
                            + " | "
                            + showSeat.getStatus()
                            + " | Rs. "
                            + showSeat.getPrice());
        }
    }
}

// ==========================================
// 5. BOOKING SERVICE
// ==========================================

class BookingService {

    private Map<String, Booking> bookings;
    private PaymentService paymentService;

    public BookingService(PaymentService paymentService) {

        this.bookings = new ConcurrentHashMap<>();
        this.paymentService = paymentService;
    }

    public Booking bookSeats(User user, Show show,
            List<String> seatIds) {

        // Synchronize on the show.
        // Only one booking operation for this show
        // can execute this critical section at a time.

        synchronized (show) {

            if (seatIds == null || seatIds.isEmpty()) {
                throw new IllegalArgumentException(
                        "Please select at least one seat");
            }

            // Reject duplicate seat IDs in the same request.

            Set<String> uniqueSeatIds = new HashSet<>(seatIds);

            if (uniqueSeatIds.size() != seatIds.size()) {
                throw new IllegalArgumentException(
                        "Duplicate seat selection");
            }

            List<ShowSeat> selectedSeats = new ArrayList<>();

            double totalAmount = 0;

            // STEP 1: Validate ALL seats before changing
            // the status of ANY seat.

            for (String seatId : seatIds) {

                ShowSeat showSeat = show.getShowSeat(seatId);

                if (showSeat == null) {
                    throw new IllegalArgumentException(
                            "Invalid seat: " + seatId);
                }

                if (showSeat.getStatus() != SeatStatus.AVAILABLE) {
                    throw new IllegalStateException(
                            "Seat "
                                    + showSeat.getSeat().getSeatNumber()
                                    + " is not available");
                }

                selectedSeats.add(showSeat);

                totalAmount += showSeat.getPrice();
            }

            // STEP 2: Lock all selected seats.

            for (ShowSeat showSeat : selectedSeats) {
                showSeat.setStatus(SeatStatus.LOCKED);
            }

            // STEP 3: Create booking.

            String bookingId = UUID.randomUUID().toString();

            Booking booking = new Booking(
                    bookingId,
                    user,
                    show,
                    selectedSeats,
                    totalAmount);

            Payment payment = new Payment(
                    UUID.randomUUID().toString(),
                    totalAmount);

            booking.setPayment(payment);

            // STEP 4: Process payment.

            try {

                boolean paymentSuccessful = paymentService.processPayment(payment);

                if (paymentSuccessful) {

                    // STEP 5: Confirm booking.

                    for (ShowSeat showSeat : selectedSeats) {
                        showSeat.setStatus(SeatStatus.BOOKED);
                    }

                    booking.setStatus(BookingStatus.CONFIRMED);

                    bookings.put(bookingId, booking);

                    System.out.println("Booking confirmed: "
                            + bookingId);

                    return booking;
                }

                // STEP 6: Payment failed.
                // Release every selected seat.

                releaseSeats(selectedSeats);

                booking.setStatus(BookingStatus.FAILED);

                bookings.put(bookingId, booking);

                System.out.println("Booking failed");

                return booking;

            } catch (RuntimeException exception) {

                // Release seats if payment processing throws.

                releaseSeats(selectedSeats);

                booking.setStatus(BookingStatus.FAILED);

                bookings.put(bookingId, booking);

                throw exception;
            }
        }
    }

    private void releaseSeats(List<ShowSeat> seats) {

        for (ShowSeat showSeat : seats) {
            showSeat.setStatus(SeatStatus.AVAILABLE);
        }
    }

    // ======================================
    // CANCEL BOOKING
    // ======================================

    public void cancelBooking(String bookingId, User user) {

        Booking booking = bookings.get(bookingId);

        if (booking == null) {
            throw new IllegalArgumentException(
                    "Booking not found");
        }

        Show show = booking.getShow();

        synchronized (show) {

            if (!booking.getUser().getUserId()
                    .equals(user.getUserId())) {

                throw new IllegalStateException(
                        "You cannot cancel another user's booking");
            }

            if (booking.getStatus() != BookingStatus.CONFIRMED) {

                throw new IllegalStateException(
                        "Only confirmed bookings can be cancelled");
            }

            // Release booked seats.

            for (ShowSeat showSeat : booking.getBookedSeats()) {
                showSeat.setStatus(SeatStatus.AVAILABLE);
            }

            // Refund payment.

            paymentService.refundPayment(booking.getPayment());

            booking.setStatus(BookingStatus.CANCELLED);

            System.out.println("Booking cancelled: "
                    + bookingId);
        }
    }

    public Booking getBooking(String bookingId) {
        return bookings.get(bookingId);
    }
}

// ==========================================
// 6. MAIN CLASS
// ==========================================

public class BookMyShow {

    public static void main(String[] args) throws Exception {

        // ======================================
        // CREATE CITY
        // ======================================

        City city = new City("C1", "Delhi");

        // ======================================
        // CREATE THEATRE
        // ======================================

        Theatre theatre = new Theatre(
                "T1",
                "PVR Cinemas",
                city);

        city.addTheatre(theatre);

        // ======================================
        // CREATE SCREEN
        // ======================================

        Screen screen = new Screen(
                "SC1",
                "Screen 1");

        theatre.addScreen(screen);

        // ======================================
        // CREATE PHYSICAL SEATS
        // ======================================

        screen.addSeat(new Seat("A1", "A1", SeatType.REGULAR));
        screen.addSeat(new Seat("A2", "A2", SeatType.REGULAR));
        screen.addSeat(new Seat("A3", "A3", SeatType.PREMIUM));
        screen.addSeat(new Seat("A4", "A4", SeatType.RECLINER));

        // ======================================
        // CREATE MOVIE
        // ======================================

        Movie movie = new Movie(
                "M1",
                "Avengers",
                "English",
                180,
                "Action");

        // ======================================
        // CREATE SHOWS
        // ======================================

        Show show1 = new Show(
                "SH1",
                movie,
                screen,
                LocalDateTime.of(2026, 11, 7, 18, 0));

        Show show2 = new Show(
                "SH2",
                movie,
                screen,
                LocalDateTime.of(2026, 11, 7, 21, 0));

        // ======================================
        // INITIALIZE MOVIE SERVICE
        // ======================================

        MovieService movieService = new MovieService();

        movieService.addMovie(movie);
        movieService.addShow(show1);
        movieService.addShow(show2);

        // ======================================
        // SEARCH MOVIE
        // ======================================

        System.out.println("Searching movies:");

        List<Movie> searchedMovies = movieService.searchMovies("Avengers");

        for (Movie m : searchedMovies) {
            System.out.println(m.getName());
        }

        // ======================================
        // FIND SHOWS
        // ======================================

        System.out.println("\nAvailable shows:");

        List<Show> availableShows = movieService.getShows("M1", "Delhi");

        for (Show show : availableShows) {

            System.out.println(
                    show.getShowId()
                            + " | "
                            + show.getStartTime()
                            + " | "
                            + show.getScreen().getTheatre().getName());
        }

        // ======================================
        // CREATE USERS
        // ======================================

        User user1 = new User(
                "U1",
                "Rahul",
                "rahul@gmail.com");

        User user2 = new User(
                "U2",
                "Amit",
                "amit@gmail.com");

        // ======================================
        // CREATE SERVICES
        // ======================================

        PaymentService paymentService = new PaymentService(true);

        BookingService bookingService = new BookingService(paymentService);

        // ======================================
        // SHOW AVAILABLE SEATS
        // ======================================

        movieService.showAvailableSeats(show1);

        // ======================================
        // DOUBLE BOOKING TEST
        // ======================================

        System.out.println("\n===== DOUBLE BOOKING TEST =====");

        CountDownLatch startSignal = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        Runnable user1Task = () -> {

            try {

                startSignal.await();

                Booking booking = bookingService.bookSeats(
                        user1,
                        show1,
                        Arrays.asList("A1", "A2"));

                System.out.println(
                        "User 1 booking status: "
                                + booking.getStatus());

            } catch (Exception e) {

                System.out.println(
                        "User 1: " + e.getMessage());
            }
        };

        Runnable user2Task = () -> {

            try {

                startSignal.await();

                Booking booking = bookingService.bookSeats(
                        user2,
                        show1,
                        Arrays.asList("A1", "A3"));

                System.out.println(
                        "User 2 booking status: "
                                + booking.getStatus());

            } catch (Exception e) {

                System.out.println(
                        "User 2: " + e.getMessage());
            }
        };

        executor.submit(user1Task);
        executor.submit(user2Task);

        // Both threads start attempting booking together.

        startSignal.countDown();

        executor.shutdown();

        executor.awaitTermination(10, TimeUnit.SECONDS);

        // ======================================
        // CHECK FINAL SEAT STATUS
        // ======================================

        System.out.println("\n===== FINAL SEAT STATUS =====");

        movieService.showAvailableSeats(show1);

        // ======================================
        // CHECK SECOND SHOW
        // ======================================

        System.out.println("\n===== SECOND SHOW STATUS =====");

        movieService.showAvailableSeats(show2);

        // ======================================
        // CANCELLATION DEMONSTRATION
        // ======================================

        System.out.println("\n===== CANCELLATION TEST =====");

        // Find the confirmed booking belonging to user1.

        // In this example, we can retrieve it from the
        // booking map if we store the ID during booking.
        // Cancellation API is available in BookingService.
    }
}

// We create the physical Seat only once per screen, but create a separate
// ShowSeat for every seat in every show.

// This is one of the most important design decisions in BookMyShow.
// Every time we create a Show, this loop executes.
// Therefore, separate ShowSeat objects are created for each show.

// This is the relationship:
// - Seat = Physical seat information (created once).
// - ShowSeat = Seat availability and pricing for a particular show (created
// separately for every show).

// Suppose Screen 1 has 100 seats and there are 5 shows scheduled on it - 100
// physical seats and 100 × 5 = 500 ShowSeat objects

// Use separate Seat and ShowSeat classes. It avoids duplicating physical seat
// information and keeps booking-related information specific to each show.

// Current Architecture -

// City

// Theatre

// Screen → Seat

// Show → ShowSeat

// Independent seat availability per show

// Booking → Payment