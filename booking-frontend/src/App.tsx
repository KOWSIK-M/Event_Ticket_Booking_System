import { useEffect, useMemo, useState } from "react";
import {
  Bell,
  CalendarDays,
  ChevronDown,
  ChevronRight,
  Compass,
  LogOut,
  MapPin,
  Search,
  Ticket,
  UserRound,
} from "lucide-react";
import { Toaster, toast } from "sonner";
import { api, ApiError } from "./lib/api";
import "./App.css";

type EventItem = {
  id: number;
  eventCode: string;
  name: string;
  venue: string;
  category: string;
  dateTime: string;
  ticketPrice: number;
  availableSeats: number;
  image?: string;
  color?: string;
};
type Booking = {
  id: number;
  event: EventItem;
  tickets: number;
  totalPrice: number;
  status: "CONFIRMED" | "CANCELLED";
  seatNumbers?: string[];
};
type AuthResponse = { accessToken: string; email: string; role: string };
type Seat = {
  seatNumber: string;
  row: string;
  column: number;
  booked: boolean;
};
type SeatMap = {
  eventId: number;
  rows: number;
  columns: number;
  seats: Seat[];
};

const sample: EventItem[] = [
  {
    id: 1,
    eventCode: "AFTERGLOW-26",
    name: "Afterglow Sessions",
    venue: "Jawaharlal Nehru Stadium, Delhi",
    category: "Music",
    dateTime: "2027-01-20T18:30:00",
    ticketPrice: 1499,
    availableSeats: 126,
    color: "#cf593c",
    image:
      "https://images.unsplash.com/photo-1501386761578-eac5c94b800a?auto=format&fit=crop&w=1200&q=85",
  },
  {
    id: 2,
    eventCode: "SUNDAY-MARKET",
    name: "Sunday Social Market",
    venue: "Bandra Reclamation, Mumbai",
    category: "Community",
    dateTime: "2027-01-22T10:00:00",
    ticketPrice: 299,
    availableSeats: 84,
    color: "#a6b4a1",
    image:
      "https://images.unsplash.com/photo-1511795409834-ef04bbd61622?auto=format&fit=crop&w=900&q=80",
  },
  {
    id: 3,
    eventCode: "FRAME-BY-FRAME",
    name: "Frame by Frame: Indie Film Night",
    venue: "PVR Maison, Mumbai",
    category: "Film",
    dateTime: "2027-01-24T19:00:00",
    ticketPrice: 450,
    availableSeats: 42,
    color: "#d6b58b",
    image:
      "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?auto=format&fit=crop&w=900&q=80",
  },
  {
    id: 4,
    eventCode: "SLOW-SUNDAY",
    name: "Slow Sunday: Pottery & Chai",
    venue: "The Courtyard, Bengaluru",
    category: "Workshop",
    dateTime: "2027-01-28T11:00:00",
    ticketPrice: 850,
    availableSeats: 0,
    color: "#c3a4b4",
    image:
      "https://images.unsplash.com/photo-1565193298595-6c5c2a6ca9a3?auto=format&fit=crop&w=900&q=80",
  },
];
const artwork: Record<string, string> = {
  music: sample[0].image!,
  community: sample[1].image!,
  film: sample[2].image!,
  workshop: sample[3].image!,
};
const withArtwork = (event: EventItem): EventItem => ({
  ...event,
  image:
    event.image || artwork[event.category.toLowerCase()] || sample[0].image,
  color: event.color || "#a6b4a1",
});
const withBookingArtwork = (booking: Booking): Booking => ({
  ...booking,
  event: withArtwork(booking.event),
});
const dateLabel = (date: string) =>
  new Intl.DateTimeFormat("en-IN", {
    weekday: "short",
    day: "numeric",
    month: "short",
    hour: "numeric",
    minute: "2-digit",
  }).format(new Date(date));
const priceLabel = (price: number) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(price);

function App() {
  const [events, setEvents] = useState<EventItem[]>([]);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [eventsLoading, setEventsLoading] = useState(true);
  const [connected, setConnected] = useState(false);
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("All events");
  const [priceCap, setPriceCap] = useState(5000);
  const [fromDate, setFromDate] = useState("");
  const [toDate, setToDate] = useState("");
  const [page, setPage] = useState<"discover" | "tickets" | "host">("discover");
  const [email, setEmail] = useState(
    localStorage.getItem("ticket-email") ?? "",
  );
  const [role, setRole] = useState(localStorage.getItem("ticket-role") ?? "");
  const [authOpen, setAuthOpen] = useState(false);
  const [register, setRegister] = useState(false);
  const [authBusy, setAuthBusy] = useState(false);
  const [authError, setAuthError] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const [editing, setEditing] = useState<EventItem | null>(null);
  const [seatEvent, setSeatEvent] = useState<EventItem | null>(null);
  const [seatMap, setSeatMap] = useState<SeatMap | null>(null);
  const [selectedSeats, setSelectedSeats] = useState<string[]>([]);
  const [seatsLoading, setSeatsLoading] = useState(false);

  useEffect(() => {
    async function loadInitialData() {
      let admin = false;
      if (localStorage.getItem("ticket-token")) {
        try {
          const account = await api<{ email: string; role: string }>(
            "/api/auth/me",
          );
          admin = account.role === "ADMIN";
          localStorage.setItem("ticket-email", account.email);
          localStorage.setItem("ticket-role", account.role);
          setEmail(account.email);
          setRole(account.role);
        } catch {
          /* Public discovery still works when there is no valid session. */
        }
      }
      try {
        const rows = await api<EventItem[]>(
          admin ? "/api/events/manage" : "/api/events",
        );
        setEvents(rows.map(withArtwork));
        setConnected(true);
      } catch {
        setEvents(sample.map(withArtwork));
        setConnected(false);
      } finally {
        setEventsLoading(false);
      }
    }
    void loadInitialData();
  }, []);

  useEffect(() => {
    const expired = () => {
      localStorage.removeItem("ticket-token");
      localStorage.removeItem("ticket-email");
      localStorage.removeItem("ticket-role");
      setEmail("");
      setRole("");
      setBookings([]);
      setRegister(false);
      setAuthOpen(true);
      toast.error("Your sign-in expired. Please sign in again.");
    };
    window.addEventListener("ticket-session-expired", expired);
    return () => window.removeEventListener("ticket-session-expired", expired);
  }, []);

  useEffect(() => {
    if (localStorage.getItem("ticket-token")) {
      api<Booking[]>("/api/bookings/me")
        .then((rows) => setBookings(rows.map(withBookingArtwork)))
        .catch((error) => {
          if (!(error instanceof ApiError && error.status === 401))
            toast.error(
              error instanceof Error
                ? error.message
                : "Could not load your tickets",
            );
        });
    }
  }, [email]);

  const visible = useMemo(
    () =>
      events
        .filter((item) => new Date(item.dateTime) > new Date())
        .filter((item) => {
          const date = item.dateTime.slice(0, 10);
          return (
            `${item.name} ${item.venue} ${item.category}`
              .toLowerCase()
              .includes(query.toLowerCase()) &&
            (category === "All events" ||
              item.category.toLowerCase() === category.toLowerCase()) &&
            item.ticketPrice <= priceCap &&
            (!fromDate || date >= fromDate) &&
            (!toDate || date <= toDate)
          );
        }),
    [events, query, category, priceCap, fromDate, toDate],
  );

  function reportActionError(error: unknown, fallback: string) {
    if (error instanceof ApiError && error.status === 401) return;
    toast.error(error instanceof Error ? error.message : fallback);
  }

  async function submitAuth(event: React.FormEvent) {
    event.preventDefault();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setAuthError("Enter a valid email address.");
      return;
    }
    if (
      !password ||
      (register && password.length < 8) ||
      password.length > 72
    ) {
      setAuthError(
        register
          ? "Password must be between 8 and 72 characters."
          : "Enter your password.",
      );
      return;
    }
    setAuthBusy(true);
    setAuthError("");
    try {
      const result = await api<AuthResponse>(
        `/api/auth/${register ? "register" : "login"}`,
        {
          method: "POST",
          body: JSON.stringify({ email: email.trim(), password }),
        },
      );
      localStorage.setItem("ticket-token", result.accessToken);
      localStorage.setItem("ticket-email", result.email);
      localStorage.setItem("ticket-role", result.role);
      setEmail(result.email);
      setRole(result.role);
      setAuthOpen(false);
      setPassword("");
      try {
        await refreshEvents(result.role === "ADMIN");
      } catch {
        /* Keep the current listing if a refresh fails. */
      }
      toast.success(register ? "Your account is ready" : "Welcome back");
    } catch (error) {
      const message =
        error instanceof ApiError && error.status === 401
          ? "That email and password did not match. Check them and try again."
          : error instanceof ApiError && error.status === 409
            ? "An account already exists for this email. Sign in instead."
            : error instanceof ApiError && error.status === 400
              ? "Check the email address and password requirements, then try again."
              : error instanceof Error
                ? error.message
                : "Could not complete sign in";
      setAuthError(message);
    } finally {
      setAuthBusy(false);
    }
  }

  async function refreshEvents(adminView = role === "ADMIN") {
    setEvents(
      (
        await api<EventItem[]>(adminView ? "/api/events/manage" : "/api/events")
      ).map(withArtwork),
    );
    setConnected(true);
  }

  async function openSeatPicker(item: EventItem) {
    setSeatEvent(item);
    setSeatMap(null);
    setSelectedSeats([]);
    setSeatsLoading(true);
    try {
      setSeatMap(await api<SeatMap>(`/api/events/${item.id}/seats`));
    } catch (error) {
      setSeatEvent(null);
      reportActionError(error, "Could not load the seat map");
    } finally {
      setSeatsLoading(false);
    }
  }

  async function book(item: EventItem, seatNumbers: string[]) {
    if (!localStorage.getItem("ticket-token")) {
      setRegister(false);
      setAuthOpen(true);
      toast("Sign in to reserve your seats");
      return;
    }
    try {
      await api(`/api/events/${item.id}/book`, {
        method: "POST",
        body: JSON.stringify({ tickets: seatNumbers.length, seatNumbers }),
      });
      const [rows, mine] = await Promise.all([
        api<EventItem[]>("/api/events"),
        api<Booking[]>("/api/bookings/me"),
      ]);
      setEvents(rows.map(withArtwork));
      setBookings(mine.map(withBookingArtwork));
      setSeatEvent(null);
      setSelectedSeats([]);
      toast.success("Seats reserved", {
        description: `${item.name} · ${seatNumbers.join(", ")}`,
      });
    } catch (error) {
      reportActionError(error, "Booking failed");
    }
  }

  async function cancel(id: number) {
    try {
      await api(`/api/bookings/${id}/cancel`, { method: "POST" });
      setBookings((rows) =>
        rows.map((row) =>
          row.id === id ? { ...row, status: "CANCELLED" } : row,
        ),
      );
      toast.success("Booking cancelled", {
        description: "Your seats have been returned.",
      });
    } catch (error) {
      reportActionError(error, "Could not cancel");
    }
  }

  async function saveEvent(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    const body = JSON.stringify({
      eventCode: data.get("eventCode"),
      name: data.get("name"),
      venue: data.get("venue"),
      category: data.get("category"),
      dateTime: data.get("dateTime"),
      ticketPrice: Number(data.get("ticketPrice")),
      availableSeats: Number(data.get("availableSeats")),
    });
    try {
      await api(editing ? `/api/events/${editing.id}` : "/api/events", {
        method: editing ? "PUT" : "POST",
        body,
      });
      await refreshEvents();
      setEditing(null);
      toast.success(editing ? "Event updated" : "Event published");
    } catch (error) {
      reportActionError(error, "Could not save event");
    }
  }

  async function addSeats(id: number) {
    const seats = Number(window.prompt("How many seats should be added?"));
    if (!Number.isInteger(seats) || seats < 1) return;
    try {
      await api(`/api/events/${id}/add-seats`, {
        method: "POST",
        body: JSON.stringify({ seats }),
      });
      await refreshEvents();
      toast.success("Seats added");
    } catch (error) {
      reportActionError(error, "Could not add seats");
    }
  }

  async function deleteEvent(id: number) {
    if (!window.confirm("Delete this event?")) return;
    try {
      await api(`/api/events/${id}`, { method: "DELETE" });
      await refreshEvents();
      toast.success("Event deleted");
    } catch (error) {
      reportActionError(error, "Could not delete event");
    }
  }

  function logout() {
    localStorage.removeItem("ticket-token");
    localStorage.removeItem("ticket-email");
    localStorage.removeItem("ticket-role");
    setEmail("");
    setRole("");
    setBookings([]);
    setPage("discover");
    toast("You are signed out");
  }

  const openSignIn = () => {
    setRegister(false);
    setAuthError("");
    setAuthOpen(true);
  };

  return (
    <div className="site-shell">
      <Toaster position="bottom-right" richColors closeButton />
      <header className="topbar">
        <a className="wordmark" href="#top" onClick={() => setPage("discover")}>
          <span className="mark">
            <Ticket size={17} />
          </span>{" "}
          good<span>times</span>
        </a>
        <nav>
          <button
            className={page === "discover" ? "nav-link active" : "nav-link"}
            onClick={() => setPage("discover")}
          >
            Discover
          </button>
          <button
            className={page === "tickets" ? "nav-link active" : "nav-link"}
            onClick={() => (email ? setPage("tickets") : openSignIn())}
          >
            My tickets
          </button>
          {role === "ADMIN" && (
            <button
              className={page === "host" ? "nav-link active" : "nav-link"}
              onClick={() => setPage("host")}
            >
              Admin dashboard
            </button>
          )}
        </nav>
        <div className="top-actions">
          <span className="location">
            <MapPin size={15} /> Bengaluru <ChevronDown size={13} />
          </span>
          <button
            className="icon-button"
            aria-label="Notifications"
            onClick={() => toast("You’re all caught up")}
          >
            <Bell size={17} />
          </button>
          {email ? (
            <div className="account-menu">
              <button
                className="profile-trigger"
                aria-label={`Account menu for ${email}`}
                aria-expanded={accountMenuOpen}
                aria-controls="account-popover"
                onClick={() => setAccountMenuOpen((open) => !open)}
              >
                <span className="avatar">
                  <UserRound size={17} aria-hidden="true" />
                </span>
                <span className="profile-name">{email.split("@")[0]}</span>
                <ChevronDown size={14} aria-hidden="true" />
              </button>
              {accountMenuOpen && (
                <div
                  className="account-popover"
                  id="account-popover"
                  aria-label="Account options"
                >
                  <span className="account-email">{email}</span>
                  <span className="account-role">
                    {role === "ADMIN" ? "Administrator" : "Ticket holder"}
                  </span>
                  <button
                    className="sign-out-button"
                    onClick={() => {
                      logout();
                      setAccountMenuOpen(false);
                    }}
                  >
                    <LogOut size={15} aria-hidden="true" /> Sign out
                  </button>
                </div>
              )}
            </div>
          ) : (
            <button className="sign-in" onClick={openSignIn}>
              <UserRound size={15} /> Sign in
            </button>
          )}
        </div>
      </header>

      {page === "discover" && (
        <main id="top">
          <section className="hero">
            <div className="hero-copy">
              <div className="hero-kicker">
                <i /> YOUR CITY, OUT OF OFFICE
              </div>
              <h1>
                Make room for
                <br />
                <em>good times.</em>
              </h1>
              <p>
                Small plans make big stories. Find the things worth stepping out
                for.
              </p>
              <button
                className="hero-cta"
                onClick={() =>
                  document
                    .getElementById("events")
                    ?.scrollIntoView({ behavior: "smooth" })
                }
              >
                Find your next thing <ChevronRight size={16} />
              </button>
              <div className="hero-social">
                <span className="avatar-stack">
                  <i>R</i>
                  <i>M</i>
                  <i>A</i>
                </span>{" "}
                Join 2,400+ people making plans
              </div>
            </div>
            <div className="hero-art">
              <img src={sample[0].image} alt="A crowd enjoying live music" />
              <div className="art-tag">
                <b>
                  Worth leaving home for
                  <small>Find your people out there</small>
                </b>
              </div>
              <small className="art-index">A LOCAL FAVOURITE</small>
            </div>
          </section>
          <div className="ticker">
            <div>
              LIVE MUSIC <i>✳</i> GOOD FOOD <i>✳</i> NEW PEOPLE <i>✳</i> SMALL
              JOYS <i>✳</i> LIVE MUSIC <i>✳</i>
            </div>
          </div>
          <section id="events" className="events-section">
            <div className="section-heading">
              <div>
                <div className="overline">
                  <Compass size={14} /> THE CITY IS YOURS
                </div>
                <h2>
                  Find your kind of <em>weekend.</em>
                </h2>
              </div>
              <span className="event-count">
                {String(visible.length).padStart(2, "0")} things to do
              </span>
            </div>
            <div className="filter-row">
              <label className="searchbox">
                <Search size={18} />
                <input
                  placeholder="Try ‘live music’ or ‘pottery’"
                  aria-label="Search events"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                />
              </label>
              <div className="category-filters">
                {["All events", "Music", "Film", "Community", "Workshop"].map(
                  (tag) => (
                    <button
                      key={tag}
                      className={
                        category === tag
                          ? "filter-pill selected"
                          : "filter-pill"
                      }
                      onClick={() => setCategory(tag)}
                    >
                      {tag}
                    </button>
                  ),
                )}
              </div>
              <label className="price-filter">
                Up to {priceLabel(priceCap)}
                <input
                  type="range"
                  min="0"
                  max="5000"
                  step="100"
                  aria-label="Maximum ticket price"
                  value={priceCap}
                  onChange={(e) => setPriceCap(Number(e.target.value))}
                />
              </label>
              <label className="date-filter">
                From
                <input
                  type="date"
                  aria-label="Start date"
                  value={fromDate}
                  onChange={(e) => setFromDate(e.target.value)}
                />
              </label>
              <label className="date-filter">
                To
                <input
                  type="date"
                  aria-label="End date"
                  value={toDate}
                  onChange={(e) => setToDate(e.target.value)}
                />
              </label>
            </div>
            {!connected && !eventsLoading && (
              <p className="preview-note">
                Sample preview · reconnect the backend to book tickets
              </p>
            )}
            {eventsLoading ? (
              <div className="empty-state" role="status">
                <span>✳</span>
                <h3>Finding good plans…</h3>
                <p>Loading upcoming events.</p>
              </div>
            ) : visible.length ? (
              <div className="event-grid">
                {visible.map((item, index) => (
                  <article
                    className={`event-card ${index === 0 ? "featured-card" : ""}`}
                    key={item.id}
                  >
                    <div
                      className="event-photo"
                      style={{ backgroundColor: item.color }}
                    >
                      <img loading="lazy" src={item.image} alt="" />
                      <span className="event-category">{item.category}</span>
                      <button
                        className="save-button"
                        aria-label={`Save ${item.name}`}
                        onClick={() =>
                          toast("Saved for later", { description: item.name })
                        }
                      >
                        ♡
                      </button>
                      {index === 0 && (
                        <span className="featured-label">
                          A local favourite
                        </span>
                      )}
                    </div>
                    <div className="event-content">
                      <div className="event-date">
                        <CalendarDays size={14} />
                        {dateLabel(item.dateTime)}
                      </div>
                      <h3>{item.name}</h3>
                      <p className="venue">
                        <MapPin size={14} />
                        {item.venue}
                      </p>
                      <div className="event-footer">
                        <div>
                          <strong>{priceLabel(item.ticketPrice)}</strong>
                          <small>
                            {item.availableSeats
                              ? `${item.availableSeats} spots left`
                              : "Sold out"}
                          </small>
                        </div>
                        <div className="booking-controls">
                          <button
                            className="book-button"
                            disabled={
                              !connected ||
                              !item.availableSeats ||
                              new Date(item.dateTime) < new Date()
                            }
                            onClick={() => openSeatPicker(item)}
                          >
                            {!connected
                              ? "Preview only"
                              : item.availableSeats
                                ? "Choose seats"
                                : "Sold out"}
                          </button>
                        </div>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            ) : (
              <div className="empty-state">
                <span>✳</span>
                <h3>
                  {connected && events.length === 0
                    ? "No upcoming events yet."
                    : "No plans found (yet)."}
                </h3>
                <p>
                  {connected && events.length === 0
                    ? role === "ADMIN"
                      ? "Create your first event from the admin dashboard."
                      : "Check back soon. New events will appear here when they’re published."
                    : "Try another search or switch up the category."}
                </p>
                {connected && events.length === 0 && role === "ADMIN" ? (
                  <button
                    className="book-button"
                    onClick={() => setPage("host")}
                  >
                    Open admin dashboard
                  </button>
                ) : (
                  <button
                    onClick={() => {
                      setQuery("");
                      setCategory("All events");
                    }}
                  >
                    Clear filters
                  </button>
                )}
              </div>
            )}
            <div className="view-more">
              <span>Good things happen when you look around.</span>
              <button onClick={() => toast("You’re all caught up on events")}>
                That’s everything <ChevronDown size={15} />
              </button>
            </div>
          </section>
          <section className="host-callout">
            <div className="host-stamp">✳</div>
            <div>
              <span>FOR THE PEOPLE WHO MAKE IT HAPPEN</span>
              <h2>
                Got a good thing
                <br />
                going on?
              </h2>
              <p>Bring your people together. We’ll help fill the room.</p>
            </div>
            <button
              onClick={() =>
                role === "ADMIN"
                  ? setPage("host")
                  : email
                    ? toast("Event hosting is available to admin accounts.")
                    : openSignIn()
              }
            >
              Host an event <ChevronRight size={16} />
            </button>
          </section>
        </main>
      )}

      {page === "tickets" && (
        <main className="content-page">
          <div className="overline">YOUR PLANS</div>
          <h1>
            Good things <em>ahead.</em>
          </h1>
          <p className="page-intro">The moments you’ve made room for.</p>
          {bookings.length ? (
            <div className="booking-list">
              {bookings.map((row) => (
                <article className="booking-row" key={row.id}>
                  <img src={row.event.image} alt="" />
                  <div>
                    <span>{dateLabel(row.event.dateTime)}</span>
                    <h3>{row.event.name}</h3>
                    <p>
                      {row.tickets} ticket{row.tickets === 1 ? "" : "s"}
                      {row.seatNumbers?.length
                        ? ` · Seats ${row.seatNumbers.join(", ")}`
                        : ""}{" "}
                      · {priceLabel(row.totalPrice)}
                    </p>
                  </div>
                  <b className={`status ${row.status.toLowerCase()}`}>
                    {row.status}
                  </b>
                  {row.status === "CONFIRMED" &&
                    new Date(row.event.dateTime) > new Date() && (
                      <button
                        className="cancel-button"
                        onClick={() => cancel(row.id)}
                      >
                        Cancel booking
                      </button>
                    )}
                </article>
              ))}
            </div>
          ) : (
            <div className="empty-state">
              <span>✳</span>
              <h3>Your calendar is wide open.</h3>
              <p>Find a plan that feels like you and we’ll save your spot.</p>
              <button
                className="book-button"
                onClick={() => setPage("discover")}
              >
                Explore events
              </button>
            </div>
          )}
        </main>
      )}

      {page === "host" && role === "ADMIN" && (
        <main className="content-page admin-dashboard">
          <div className="overline">GOODTIMES MANAGEMENT</div>
          <h1>
            Admin <em>dashboard.</em>
          </h1>
          <p className="page-intro">
            Manage event listings, ticket inventory and publishing.
          </p>
          <div className="admin-stats">
            <article>
              <span>UPCOMING EVENTS</span>
              <strong>{events.length}</strong>
            </article>
            <article>
              <span>AVAILABLE SEATS</span>
              <strong>
                {events.reduce((total, item) => total + item.availableSeats, 0)}
              </strong>
            </article>
            <article>
              <span>ADMIN ACCOUNT</span>
              <strong>{email}</strong>
            </article>
          </div>
          <h2 className="manage-title" id="event-form">
            {editing ? "Edit event" : "Publish an event"}
          </h2>
          <form
            key={editing?.id ?? "new"}
            className="admin-form"
            onSubmit={saveEvent}
          >
            <label>
              Event name
              <input
                name="name"
                required
                placeholder="A night worth remembering"
                defaultValue={editing?.name ?? ""}
              />
            </label>
            <label>
              Event code
              <input
                name="eventCode"
                required
                placeholder="NIGHT-OUT-27"
                defaultValue={editing?.eventCode ?? ""}
              />
            </label>
            <label>
              Venue
              <input
                name="venue"
                required
                placeholder="Venue and city"
                defaultValue={editing?.venue ?? ""}
              />
            </label>
            <label>
              Category
              <select
                name="category"
                defaultValue={editing?.category ?? "Music"}
              >
                <option>Music</option>
                <option>Film</option>
                <option>Community</option>
                <option>Workshop</option>
                <option>Conference</option>
                <option>Sports</option>
                <option>Theatre</option>
              </select>
            </label>
            <label>
              Date and time
              <input
                name="dateTime"
                type="datetime-local"
                required
                defaultValue={editing?.dateTime.slice(0, 16) ?? ""}
              />
            </label>
            <label>
              Ticket price (₹)
              <input
                name="ticketPrice"
                type="number"
                min="0"
                step="0.01"
                required
                defaultValue={editing?.ticketPrice ?? ""}
              />
            </label>
            <label>
              Available seats
              <input
                name="availableSeats"
                type="number"
                min="0"
                required
                defaultValue={editing?.availableSeats ?? ""}
              />
            </label>
            <button className="book-button">
              {editing ? "Save changes" : "Publish event"}{" "}
              <ChevronRight size={16} />
            </button>
            {editing && (
              <button
                type="button"
                className="cancel-button"
                onClick={() => setEditing(null)}
              >
                Stop editing
              </button>
            )}
          </form>
          <div className="admin-list-heading">
            <h2 className="manage-title">Event listings</h2>
            <button
              className="text-button"
              onClick={() => {
                setEditing(null);
                document
                  .getElementById("event-form")
                  ?.scrollIntoView({ behavior: "smooth" });
              }}
            >
              + New event
            </button>
          </div>
          <div className="manage-list">
            {events.map((item) => (
              <article className="manage-row" key={item.id}>
                <div>
                  <b>{item.name}</b>
                  <small>
                    {item.eventCode} · {item.availableSeats} seats left ·{" "}
                    {dateLabel(item.dateTime)}
                  </small>
                </div>
                <div>
                  <button
                    onClick={() => {
                      setEditing(item);
                      document
                        .getElementById("event-form")
                        ?.scrollIntoView({ behavior: "smooth" });
                    }}
                  >
                    Edit
                  </button>
                  <button onClick={() => addSeats(item.id)}>Add seats</button>
                  <button
                    className="danger-link"
                    onClick={() => deleteEvent(item.id)}
                  >
                    Delete
                  </button>
                </div>
              </article>
            ))}
          </div>
        </main>
      )}

      <footer className="footer">
        <a className="wordmark" href="#top">
          <span className="mark">
            <Ticket size={16} />
          </span>{" "}
          good<span>times</span>
        </a>
        <span>Find your people. Find your thing.</span>
        <div>
          <button
            onClick={() =>
              toast(
                connected
                  ? "Connected to your event service"
                  : "Sample preview mode",
              )
            }
          >
            {connected ? "Live listings" : "Preview mode"}
          </button>
          <span>Made for going out © 2026</span>
        </div>
      </footer>

      {seatEvent && (
        <div
          className="modal-backdrop seat-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setSeatEvent(null);
          }}
        >
          <section
            className="seat-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="seat-title"
          >
            <button
              className="modal-close"
              aria-label="Close seat picker"
              onClick={() => setSeatEvent(null)}
            >
              ×
            </button>
            <div className="overline">CHOOSE YOUR VIEW</div>
            <h2 id="seat-title">{seatEvent.name}</h2>
            <p className="seat-subtitle">
              {dateLabel(seatEvent.dateTime)} · {seatEvent.venue}
            </p>
            {seatsLoading ? (
              <div className="seat-loading">Loading available seats…</div>
            ) : (
              seatMap && (
                <>
                  <div className="screen-curve">
                    <span>SCREEN</span>
                  </div>
                  <div className="seat-legend">
                    <span>
                      <i className="legend-seat available" /> Available
                    </span>
                    <span>
                      <i className="legend-seat chosen" /> Selected
                    </span>
                    <span>
                      <i className="legend-seat occupied" /> Taken
                    </span>
                  </div>
                  <div className="seat-map" aria-label="Movie theater seat map">
                    {Object.entries(
                      seatMap.seats.reduce<Record<string, Seat[]>>(
                        (rows, seat) => {
                          (rows[seat.row] ??= []).push(seat);
                          return rows;
                        },
                        {},
                      ),
                    ).map(([row, seats]) => (
                      <div className="seat-row" key={row}>
                        <span className="row-label">{row}</span>
                        <div className="seat-row-items">
                          {seats.map((seat) => (
                            <button
                              key={seat.seatNumber}
                              type="button"
                              className={`cinema-seat ${seat.booked ? "occupied" : selectedSeats.includes(seat.seatNumber) ? "chosen" : "available"} ${seat.column === 6 ? "aisle-gap" : ""}`}
                              disabled={seat.booked}
                              aria-label={`Row ${seat.row}, seat ${seat.column}${seat.booked ? ", taken" : selectedSeats.includes(seat.seatNumber) ? ", selected" : ", available"}`}
                              aria-pressed={selectedSeats.includes(
                                seat.seatNumber,
                              )}
                              onClick={() =>
                                setSelectedSeats((current) =>
                                  current.includes(seat.seatNumber)
                                    ? current.filter(
                                        (s) => s !== seat.seatNumber,
                                      )
                                    : current.length >=
                                        Math.min(6, seatEvent.availableSeats)
                                      ? current
                                      : [...current, seat.seatNumber],
                                )
                              }
                            >
                              {seat.column}
                            </button>
                          ))}
                        </div>
                        <span className="row-label">{row}</span>
                      </div>
                    ))}
                  </div>
                  <div className="seat-summary">
                    <div>
                      <strong>
                        {selectedSeats.length} seat
                        {selectedSeats.length === 1 ? "" : "s"} selected
                      </strong>
                      <small>
                        {selectedSeats.length
                          ? selectedSeats.join(" · ")
                          : "Select up to 6 seats"}
                      </small>
                    </div>
                    <strong>
                      {priceLabel(seatEvent.ticketPrice * selectedSeats.length)}
                    </strong>
                  </div>
                  <button
                    className="book-button seat-confirm"
                    disabled={!selectedSeats.length}
                    onClick={() => void book(seatEvent, selectedSeats)}
                  >
                    Continue · {selectedSeats.length || 0} seat
                    {selectedSeats.length === 1 ? "" : "s"}{" "}
                    <ChevronRight size={16} />
                  </button>
                </>
              )
            )}
          </section>
        </div>
      )}

      {authOpen && (
        <div
          className="modal-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget && !authBusy)
              setAuthOpen(false);
          }}
        >
          <section
            className="auth-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="auth-title"
          >
            <button
              className="modal-close"
              aria-label="Close sign in dialog"
              disabled={authBusy}
              onClick={() => setAuthOpen(false)}
            >
              ×
            </button>
            <span className="auth-mark">
              <Ticket size={20} />
            </span>
            <div className="overline">YOUR NEXT GOOD TIME</div>
            <div className="auth-tabs" role="group" aria-label="Account access">
              <button
                type="button"
                aria-pressed={!register}
                className={!register ? "selected" : ""}
                onClick={() => {
                  setRegister(false);
                  setAuthError("");
                }}
              >
                Sign in
              </button>
              <button
                type="button"
                aria-pressed={register}
                className={register ? "selected" : ""}
                onClick={() => {
                  setRegister(true);
                  setAuthError("");
                }}
              >
                Create account
              </button>
            </div>
            <h2 id="auth-title">
              {register ? "Come on in." : "Welcome back."}
            </h2>
            <p>
              {register
                ? "Create your account to save tickets and make plans."
                : "Sign in to find your tickets and pick up where you left off."}
            </p>
            <form onSubmit={submitAuth} noValidate>
              <label>
                Email address
                <input
                  type="email"
                  autoComplete="email"
                  required
                  value={email}
                  onChange={(event) => {
                    setEmail(event.target.value);
                    setAuthError("");
                  }}
                  placeholder="you@example.com"
                  aria-invalid={!!authError}
                />
              </label>
              <label>
                Password
                <span className="password-input">
                  <input
                    type={showPassword ? "text" : "password"}
                    minLength={register ? 8 : undefined}
                    maxLength={72}
                    autoComplete={
                      register ? "new-password" : "current-password"
                    }
                    required
                    value={password}
                    onChange={(event) => {
                      setPassword(event.target.value);
                      setAuthError("");
                    }}
                    placeholder={
                      register ? "At least 8 characters" : "Your password"
                    }
                    aria-invalid={!!authError}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((value) => !value)}
                  >
                    {showPassword ? "Hide" : "Show"}
                  </button>
                </span>
                {register && (
                  <small className="field-hint">
                    Use 8–72 characters. Your password is stored securely.
                  </small>
                )}
              </label>
              {authError && (
                <p className="auth-error" role="alert">
                  {authError}
                </p>
              )}
              <button className="book-button" disabled={authBusy}>
                {authBusy
                  ? "Please wait…"
                  : register
                    ? "Create account"
                    : "Sign in"}{" "}
                {!authBusy && <ChevronRight size={16} />}
              </button>
            </form>
            <p className="auth-privacy">
              Your account is only used to manage your event bookings.
            </p>
          </section>
        </div>
      )}
    </div>
  );
}

export default App;
