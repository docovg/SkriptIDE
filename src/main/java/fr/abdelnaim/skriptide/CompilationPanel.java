package fr.abdelnaim.skriptide;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;
import java.nio.file.Path;

public final class CompilationPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextArea output = new JTextArea();
    private final JLabel header = new JLabel("Compilation");

    public CompilationPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder());

        header.setFont(header.getFont().deriveFont(Font.BOLD, 11f));
        header.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));

        JPanel headerBar = new JPanel(new BorderLayout());
        headerBar.setName("compilationHeaderBar");
        headerBar.add(header, BorderLayout.WEST);

        output.setEditable(false);
        output.setRows(7);
        output.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JScrollPane scrollPane = new JScrollPane(output);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        add(headerBar, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void showResult(CompileResult result, Path projectDirectory) {
        StringBuilder builder = new StringBuilder();
        for (Diagnostic diagnostic : result.diagnostics()) {
            builder.append('[').append(diagnostic.severity()).append("] ");
            if (diagnostic.file() != null) {
                builder.append(projectDirectory.relativize(diagnostic.file()));
                if (diagnostic.line() > 0) {
                    builder.append(':').append(diagnostic.line());
                }
                builder.append(" — ");
            }
            builder.append(diagnostic.message()).append('\n');
        }
        for (Path path : result.outputs()) {
            builder.append("[OUTPUT] ").append(path).append('\n');
        }
        output.setText(builder.toString());
        output.setCaretPosition(0);
    }
}
