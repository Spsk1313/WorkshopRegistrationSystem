import java.util.ArrayDeque;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.Scanner;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.regex.Pattern;

public class WorkshopRegistration {

    private static final int MAX_PARTICIPANTS = 3;
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-zA-Z0-9]");

    public static void main(String[] args) {
        Queue<String> confirmedParticipants = new ArrayBlockingQueue<>(MAX_PARTICIPANTS);
        Queue<String> waitlistedParticipants = new ArrayDeque<>();

        System.out.println("Workshop Registration System");

        try (Scanner scanner = new Scanner(System.in)) {
            boolean quit = false;

            while (!quit) {
                printMenu();
                Command cmd = getCommand(scanner);

                String output = switch (cmd.command()) {
                    case JOIN -> join(cmd.id(), confirmedParticipants, waitlistedParticipants);
                    case CANCEL -> cancel(cmd.id(), confirmedParticipants, waitlistedParticipants);
                    case STATUS -> getStatus(confirmedParticipants, waitlistedParticipants);
                    case EXIT -> {
                        quit = true;
                        yield "BYE";
                    }
                };

                System.out.println(output);
            }
        } catch (NoSuchElementException ex) {
            System.out.println("\nInput closed. Exiting program.");
        }
    }

    private static String join(
            String id,
            Queue<String> confirmedParticipants,
            Queue<String> waitlistedParticipants) {

        if (confirmedParticipants.contains(id) || waitlistedParticipants.contains(id)) {
            return "DUPLICATE";
        }

        if (confirmedParticipants.offer(id)) {
            return "CONFIRMED";
        }

        waitlistedParticipants.offer(id);
        return "WAITLISTED";
    }

    private static String cancel(
            String id,
            Queue<String> confirmedParticipants,
            Queue<String> waitlistedParticipants) {

        if (confirmedParticipants.remove(id)) {
            if (!waitlistedParticipants.isEmpty()) {
                String nextCandidate = waitlistedParticipants.poll();
                confirmedParticipants.offer(nextCandidate);
                return "PROMOTED " + nextCandidate;
            }

            return "CANCELLED";
        }

        if (waitlistedParticipants.remove(id)) {
            return "CANCELLED";
        }

        return "NOT_FOUND";
    }

    private static String getStatus(
            Queue<String> confirmedParticipants,
            Queue<String> waitlistedParticipants) {

        return "CONFIRMED: " + formatQueue(confirmedParticipants)
                + " | WAITING: " + formatQueue(waitlistedParticipants);
    }

    private static String formatQueue(Queue<String> participants) {
        return participants.isEmpty() ? "-" : String.join(" ", participants);
    }

    public static void printMenu() {
        System.out.println("AVAILABLE COMMANDS (CASE-SENSITIVE)");
        System.out.println("JOIN <id> - to register for workshop");
        System.out.println("CANCEL <id> - to cancel your registration");
        System.out.println("STATUS - to see your registration status");
        System.out.println("EXIT - to exit the program");
    }

    public static Command getCommand(Scanner scanner) {
        while (true) {
            try {
                System.out.print("Please choose a command from the list above: ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) {
                    throw new IllegalArgumentException("Please follow the format given in menu above.");
                }

                String[] tokens = input.split("\\s+");

                if (tokens.length > 2) {
                    throw new IllegalArgumentException("Please follow the format given in menu above.");
                }

                CommandType command = CommandType.fromString(tokens[0]);
                String id = tokens.length == 2 ? tokens[1] : null;

                if (command.requiresId() && id == null) {
                    throw new IllegalArgumentException(command + " requires an ID.");
                }

                if (!command.requiresId() && id != null) {
                    throw new IllegalArgumentException(command + " does not accept an ID.");
                }

                if (id != null && NON_ALPHANUMERIC.matcher(id).find()) {
                    throw new IllegalArgumentException("Please use alphanumeric IDs only.");
                }

                return new Command(command, id);

            } catch (IllegalArgumentException ex) {
                System.out.println(ex.getMessage());
            }
        }
    }

    public enum CommandType {
        JOIN(true),
        CANCEL(true),
        STATUS(false),
        EXIT(false);

        private final boolean requiresId;

        CommandType(boolean requiresId) {
            this.requiresId = requiresId;
        }

        public boolean requiresId() {
            return requiresId;
        }

        public static CommandType fromString(String input) {
            try {
                return CommandType.valueOf(input);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("INVALID");
            }
        }
    }

    public record Command(
            CommandType command,
            String id) {
    }
}