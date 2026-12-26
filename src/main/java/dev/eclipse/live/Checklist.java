package dev.eclipse.live;

import dev.eclipse.Eclipse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** What you want to do every day. At midnight all of it is open again. */
final class Checklist implements TextList {
    private static final String DONE = " (done)";
    private static final String KEY = "checklist.done";

    private final PhraseList tasks = new PhraseList("checklist");
    /** The day, then what is done on it. */
    private List<String> done = Eclipse.CONFIG.get(KEY, "").lines().toList();

    /** The open ones, one per line. */
    String text() {
        List<String> now = today(done, LocalDate.now().toString());
        return tasks.phrases().stream().filter(task -> !now.contains(task)).collect(Collectors.joining("\n"));
    }

    /** Without what was done on another day. */
    static List<String> today(List<String> done, String day) {
        return !done.isEmpty() && done.getFirst().equals(day) ? done.subList(1, done.size()) : List.of();
    }

    private static String task(String line) {
        return line.endsWith(DONE) ? line.substring(0, line.length() - DONE.length()) : line;
    }

    @Override
    public List<String> phrases() {
        List<String> now = today(done, LocalDate.now().toString());
        return tasks.phrases().stream().map(task -> now.contains(task) ? task + DONE : task).toList();
    }

    @Override
    public boolean add(String text) {
        return !text.isBlank() && tasks.add(task(text.strip()));
    }

    @Override
    public void remove(String line) {
        tasks.remove(task(line));
    }

    @Override
    public String action() {
        return "Done";
    }

    /** A second time opens it again. */
    @Override
    public boolean use(String line) {
        String day = LocalDate.now().toString();
        List<String> next = new ArrayList<>(today(done, day));
        if (!next.remove(task(line))) next.add(task(line));
        next.addFirst(day);
        done = next;
        Eclipse.CONFIG.set(KEY, String.join("\n", done));
        Eclipse.CONFIG.save();
        return true;
    }
}
