import java.awt.BorderLayout;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Standalone local launcher. Authentication stays in the client's Microsoft Login menu. */
public final class CosmicRuinLauncher {
    private static final String TITLE = "Cosmic Client 2.7.10.bc85b";

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--check".equals(args[0])) {
            Path base = bundleDirectory();
            System.out.println("Client: " + Files.isRegularFile(base.resolve("RuinClient.jar")));
            System.out.println("Libraries: " + Files.isDirectory(base.resolve("libs")));
            System.out.println("Natives: " + Files.isDirectory(base.resolve("natives")));
            System.out.println("Java: " + Files.isRegularFile(Paths.get(System.getProperty("java.home"), "bin", "javaw.exe")));
            return;
        }
        SwingUtilities.invokeLater(CosmicRuinLauncher::showWindow);
    }

    private static Path bundleDirectory() throws Exception {
        URI location = CosmicRuinLauncher.class.getProtectionDomain().getCodeSource().getLocation().toURI();
        return Paths.get(location).toAbsolutePath().getParent();
    }

    private static void showWindow() {
        try {
            Path base = bundleDirectory();
            JFrame frame = new JFrame(TITLE);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.getContentPane().setBackground(new Color(23, 19, 45));
            frame.setLayout(new BorderLayout(12, 12));
            try {
                Image logo = ImageIO.read(CosmicRuinLauncher.class.getResourceAsStream("/launcher-logo.png"));
                JLabel banner = new JLabel(new ImageIcon(logo.getScaledInstance(260, 132, Image.SCALE_SMOOTH)));
                banner.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
                frame.add(banner, BorderLayout.NORTH);
                frame.setIconImage(ImageIO.read(CosmicRuinLauncher.class.getResourceAsStream("/dock.png")));
            } catch (Exception ignored) { }

            JPanel fields = new JPanel();
            fields.setOpaque(false);
            fields.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
            fields.setLayout(new javax.swing.BoxLayout(fields, javax.swing.BoxLayout.Y_AXIS));
            JTextField name = new JTextField(System.getProperty("user.name", "Player"));
            JTextField game = new JTextField(defaultGameDirectory().toString());
            JLabel nameLabel = label("Player name (local session)");
            JLabel pathLabel = label("Minecraft folder");
            fields.add(nameLabel);
            fields.add(name);
            fields.add(javax.swing.Box.createVerticalStrut(10));
            fields.add(pathLabel);
            fields.add(game);
            frame.add(fields, BorderLayout.CENTER);

            JPanel actions = new JPanel();
            actions.setOpaque(false);
            actions.setBorder(BorderFactory.createEmptyBorder(8, 12, 14, 12));
            JButton browse = new JButton("Browse...");
            browse.addActionListener(e -> {
                JFileChooser chooser = new JFileChooser(game.getText());
                chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION)
                    game.setText(chooser.getSelectedFile().getAbsolutePath());
            });
            JButton launch = new JButton("Launch Client");
            launch.addActionListener(e -> {
                final Path gamePath = Paths.get(game.getText()).toAbsolutePath();
                final String playerName = name.getText().trim();
                launch.setEnabled(false);
                launch.setText("Checking updates...");
                new SwingWorker<String, Void>() {
                    @Override protected String doInBackground() throws Exception {
                        String result;
                        Path client;
                        try {
                            ClientUpdater.Result update = ClientUpdater.update(base);
                            client = update.client;
                            result = update.message;
                        } catch (Exception updateError) {
                            client = ClientUpdater.cachedClient(base);
                            if (!Files.isRegularFile(client)) throw updateError;
                            result = "Update unavailable (" + updateError.getMessage()
                                    + "). Starting the installed client.";
                        }
                        launch(base, gamePath, playerName, client);
                        return result;
                    }
                    @Override protected void done() {
                        try {
                            String result = get();
                            launch.setText("Client started");
                            JOptionPane.showMessageDialog(frame,
                                    result + "\nUse Accounts > Microsoft Login on the game menu for online servers.",
                                    TITLE, JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception problem) {
                            launch.setEnabled(true);
                            launch.setText("Launch Client");
                            Throwable cause = problem.getCause() == null ? problem : problem.getCause();
                            JOptionPane.showMessageDialog(frame, cause.getMessage(), "Launch failed",
                                    JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }.execute();
            });
            actions.add(browse);
            actions.add(launch);
            frame.add(actions, BorderLayout.SOUTH);
            frame.setMinimumSize(new Dimension(360, 340));
            frame.pack();
            frame.setSize(430, 360);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        } catch (Exception problem) {
            JOptionPane.showMessageDialog(null, problem.toString(), "Launcher error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JLabel label(String text) {
        JLabel result = new JLabel(text);
        result.setForeground(Color.WHITE);
        result.setFont(result.getFont().deriveFont(Font.BOLD));
        return result;
    }

    private static Path defaultGameDirectory() {
        String appdata = System.getenv("APPDATA");
        return Paths.get(appdata == null ? System.getProperty("user.home") : appdata, ".minecraft");
    }

    private static void launch(Path base, Path game, String name, Path client) throws Exception {
        if (!name.matches("[A-Za-z0-9_]{3,16}"))
            throw new IllegalArgumentException("Enter a Minecraft player name (3–16 letters, numbers or underscores).");
        Path libs = base.resolve("libs");
        Path natives = base.resolve("natives");
        Path assets = base.resolve("assets");
        if (!Files.isRegularFile(assets.resolve("indexes").resolve("1.8.json")))
            assets = game.resolve("assets");
        if (!Files.isRegularFile(client) || !Files.isDirectory(libs) || !Files.isDirectory(natives))
            throw new IllegalStateException("Client files are missing from the launcher folder.");
        if (!Files.isRegularFile(assets.resolve("indexes").resolve("1.8.json")))
            throw new IllegalStateException("Minecraft 1.8 assets are missing from the launcher and Minecraft folder.");
        Path java = Paths.get(System.getProperty("java.home"), "bin", "javaw.exe");
        if (!Files.isRegularFile(java)) java = Paths.get(System.getProperty("java.home"), "bin", "java.exe");
        if (!Files.isRegularFile(java)) throw new IllegalStateException("Java runtime was not found.");
        List<String> classpath = new ArrayList<String>();
        classpath.add(client.toString());
        try (Stream<Path> files = Files.list(libs)) {
            files.filter(p -> p.getFileName().toString().endsWith(".jar"))
                    .sorted().forEach(p -> classpath.add(p.toString()));
        }
        List<String> command = new ArrayList<String>();
        command.add(java.toString());
        command.add("-Xmx2G");
        command.add("-Djava.library.path=" + natives);
        command.add("-Dorg.lwjgl.librarypath=" + natives);
        command.add("-Dnet.java.games.input.librarypath=" + natives);
        command.add("-cp");
        command.add(String.join(File.pathSeparator, classpath));
        command.add("Start");
        command.add("--version"); command.add("Cosmic Client 2.7.10.bc85b");
        command.add("--gameDir"); command.add(game.toString());
        command.add("--assetsDir"); command.add(assets.toString());
        command.add("--assetIndex"); command.add("1.8");
        command.add("--username"); command.add(name);
        Path logs = game.resolve("Ruin");
        Files.createDirectories(logs);
        new ProcessBuilder(command).directory(base.toFile()).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.appendTo(logs.resolve("launcher.log").toFile())).start();
    }
}
