package festbuddy;

import festbuddy.core.Config;
import festbuddy.core.FestBuddyEngine;
import festbuddy.exceptions.ApiException;
import festbuddy.exceptions.FestBuddyException;
import festbuddy.ui.FestBuddyGUI;

import javax.swing.SwingUtilities;
import java.util.Scanner;

/**
 * Application entry point.
 *
 *   java festbuddy.Main            launches the Swing GUI (default)
 *   java festbuddy.Main --console  runs a plain text console session
 *
 * The console mode is handy for the demo video if a projector cannot
 * show the GUI well, and for quick testing.
 */
public class Main {

    public static void main(String[] args) {
        Config config;
        FestBuddyEngine engine;
        try {
            config = new Config("config.properties");
            engine = new FestBuddyEngine(config);
        } catch (FestBuddyException e) {
            System.err.println("Startup failed: " + e.getMessage());
            return;
        }

        boolean console = args.length > 0 && args[0].equalsIgnoreCase("--console");
        if (console) {
            runConsole(engine);
        } else {
            SwingUtilities.invokeLater(() -> new FestBuddyGUI(engine).setVisible(true));
        }
    }

    private static void runConsole(FestBuddyEngine engine) {
        System.out.println("FestBuddy console. Type 'exit' to quit.");
        System.out.println("Knowledge base: " + engine.knowledgeBaseSize() + " facts.\n");
        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("You: ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String query = scanner.nextLine().trim();
                if (query.equalsIgnoreCase("exit")) {
                    break;
                }
                if (query.isEmpty()) {
                    continue;
                }
                try {
                    System.out.println("FestBuddy: " + engine.ask(query) + "\n");
                } catch (ApiException e) {
                    System.out.println("FestBuddy: [error] " + e.getMessage() + "\n");
                }
            }
        }
        engine.shutdown();
        System.out.println("Goodbye!");
    }
}
