import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import App from "./App";
import { api } from "./lib/api";

vi.mock("./lib/api", () => ({
  api: vi.fn(),
  ApiError: class ApiError extends Error {
    readonly status: number;
    constructor(message: string, status: number) {
      super(message);
      this.status = status;
    }
  },
}));

const upcomingEvents = [
  {
    id: 11,
    eventCode: "JAZZ-27",
    name: "Jazz in the Park",
    venue: "Cubbon Park, Bengaluru",
    category: "Music",
    dateTime: "2027-01-20T18:30:00",
    ticketPrice: 1200,
    availableSeats: 18,
  },
  {
    id: 12,
    eventCode: "FILM-27",
    name: "Indie Film Evening",
    venue: "PVR Maison, Mumbai",
    category: "Film",
    dateTime: "2027-01-24T19:00:00",
    ticketPrice: 450,
    availableSeats: 0,
  },
];

const mockApi = vi.mocked(api);

afterEach(() => {
  cleanup();
  localStorage.clear();
});

describe("event discovery", () => {
  it("shows upcoming events and prevents booking a sold-out event", async () => {
    mockApi.mockResolvedValueOnce(upcomingEvents);

    render(<App />);

    expect(
      await screen.findByRole("heading", { name: "Jazz in the Park" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Indie Film Evening" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Sold out" })).toBeDisabled();
  });

  it("filters the event list by the selected category and search text", async () => {
    const user = userEvent.setup();
    mockApi.mockResolvedValueOnce(upcomingEvents);

    render(<App />);
    await screen.findByRole("heading", { name: "Jazz in the Park" });

    await user.click(screen.getByRole("button", { name: "Film" }));
    expect(
      screen.getByRole("heading", { name: "Indie Film Evening" }),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("heading", { name: "Jazz in the Park" }),
    ).not.toBeInTheDocument();

    await user.clear(screen.getByRole("textbox", { name: "Search events" }));
    await user.type(
      screen.getByRole("textbox", { name: "Search events" }),
      "no matching event",
    );
    expect(screen.getByText("No plans found (yet).")).toBeInTheDocument();
  });
});

describe("account access", () => {
  it("opens the account menu and signs out from the account control", async () => {
    const user = userEvent.setup();
    localStorage.setItem("ticket-token", "test-token");
    localStorage.setItem("ticket-email", "kowsik@example.com");
    localStorage.setItem("ticket-role", "USER");
    mockApi.mockImplementation(async (path) => {
      if (path === "/api/auth/me")
        return { email: "kowsik@example.com", role: "USER" } as never;
      if (path === "/api/events") return upcomingEvents as never;
      if (path === "/api/bookings/me") return [] as never;
      return undefined as never;
    });

    render(<App />);

    const accountButton = await screen.findByRole("button", {
      name: "Account menu for kowsik@example.com",
    });
    await user.click(accountButton);
    expect(screen.getByText("kowsik@example.com")).toBeInTheDocument();
    expect(screen.getByText("Ticket holder")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Sign out" }));
    await waitFor(() =>
      expect(localStorage.getItem("ticket-token")).toBeNull(),
    );
    expect(screen.getByRole("button", { name: /Sign in/ })).toBeInTheDocument();
  });

  it("validates malformed email before sending credentials", async () => {
    const user = userEvent.setup();
    mockApi.mockResolvedValueOnce([]);

    render(<App />);
    await screen.findByText("No upcoming events yet.");
    await user.click(screen.getByRole("button", { name: /Sign in/ }));
    await user.type(
      screen.getByRole("textbox", { name: "Email address" }),
      "not-an-email",
    );
    await user.type(screen.getByLabelText("Password"), "some-password");
    await user.click(screen.getAllByRole("button", { name: "Sign in" })[1]);

    expect(screen.getByRole("alert")).toHaveTextContent(
      "Enter a valid email address.",
    );
    expect(mockApi).toHaveBeenCalledTimes(1);
  });
});
