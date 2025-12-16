import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class OfflineExamEngine1 {

    static abstract class Question {
        String id, text, topic, explanation;
        double marks;

        Question(String id, String text, double marks, String topic, String explanation) {
            this.id = id;
            this.text = text;
            this.marks = marks;
            this.topic = topic;
            this.explanation = explanation;
        }

        void display() {
            System.out.println("\n[" + id + "] " + text + " (" + marks + " marks)");
        }

        abstract double score(String response);
    }

    static class MCQ extends Question {
        List<String> options;
        String correct;
        double negative;

        MCQ(String id, String text, List<String> options, String correct,
            double marks, double negative, String topic, String explanation) {
            super(id, text, marks, topic, explanation);
            this.options = options;
            this.correct = correct;
            this.negative = negative;
        }

        void display() {
            super.display();
            for (int i = 0; i < options.size(); i++) {
                System.out.println((char)('A' + i) + ") " + options.get(i));
            }
            System.out.print("Answer: ");
        }

        double score(String response) {
            if (response.equalsIgnoreCase(correct)) return marks;
            return -negative;
        }
    }

    static class ShortAnswer extends Question {
        List<String> keywords;

        ShortAnswer(String id, String text, List<String> keywords,
                    double marks, String topic, String explanation) {
            super(id, text, marks, topic, explanation);
            this.keywords = keywords;
        }

        void display() {
            super.display();
            System.out.print("Answer: ");
        }

        double score(String response) {
            int hit = 0;
            for (String k : keywords) {
                if (response.toLowerCase().contains(k.toLowerCase()))
                    hit++;
            }
            return (marks * hit) / keywords.size();
        }
    }

    static class TimerService {
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor();

        void start(int minutes, Runnable onEnd) {
            exec.schedule(onEnd, minutes, TimeUnit.MINUTES);
        }
    }

    List<Question> questions = new ArrayList<>();
    Map<String, String> responses = new HashMap<>();
    TimerService timer = new TimerService();
    boolean active = false;

    void load(String file) throws Exception {
        questions.clear();
        BufferedReader br = new BufferedReader(new FileReader(file));
        br.readLine();
        String l;

        while ((l = br.readLine()) != null) {
            String[] d = l.split(",", -1);

            String id = d[0];
            String type = d[1];
            String q = d[2];
            double marks = Double.parseDouble(d[5]);
            double neg = Double.parseDouble(d[6]);
            String topic = d[7];
            String exp = d[8];

            if (type.equalsIgnoreCase("MCQ")) {
                questions.add(new MCQ(
                        id, q,
                        Arrays.asList(d[3].split("\\|")),
                        d[4], marks, neg, topic, exp
                ));
            } else {
                questions.add(new ShortAnswer(
                        id, q,
                        Arrays.asList(d[4].split("\\|")),
                        marks, topic, exp
                ));
            }
        }
        br.close();
        System.out.println("Loaded " + questions.size() + " questions");
    }

    void startExam(int minutes) {
        active = true;
        Scanner sc = new Scanner(System.in);

        timer.start(minutes, () -> {
            System.out.println("\nTime up!");
            active = false;
        });

        for (Question q : questions) {
            if (!active) break;
            q.display();
            responses.put(q.id, sc.nextLine());
        }

        submit();
    }

    void submit() {
        double total = 0, max = 0;

        for (Question q : questions) {
            max += q.marks;
            total += q.score(responses.getOrDefault(q.id, ""));
        }

        System.out.println("\nFinal Score: " + total + "/" + max);
        showAllAnswers();
    }

    void showAllAnswers() {
        System.out.println("\n========== ANSWER DISCUSSION ==========");
        for (Question q : questions) {
            System.out.println("\n[" + q.id + "] " + q.text);
            System.out.println("Your Answer: " + responses.getOrDefault(q.id, "(No Answer)"));
            System.out.println("Marks: " + q.score(responses.getOrDefault(q.id, "")) + "/" + q.marks);
            System.out.println("Explanation: " + q.explanation);
        }
        System.out.println("=======================================");
    }

    public static void main(String[] args) throws Exception {
        OfflineExamEngine1 e = new OfflineExamEngine1();
        Scanner sc = new Scanner(System.in);

        System.out.println("Choose Subject:");
        System.out.println("1. Java");
        System.out.println("2. C");
        System.out.println("3. HTML");
        System.out.println("4. CSS");
        System.out.println("5. JavaScript");
        System.out.println("6. Python");
        System.out.print("Enter choice: ");

        int choice = sc.nextInt();
        sc.nextLine();

        String file = switch (choice) {
            case 1 -> "java_questions.csv";
            case 2 -> "c_questions.csv";
            case 3 -> "html_questions.csv";
            case 4 -> "css_questions.csv";
            case 5 -> "js_questions.csv";
            case 6 -> "python_questions.csv";
            default -> throw new IllegalArgumentException("Invalid choice");
        };

        e.load(file);
        System.out.print("Enter exam duration (minutes): ");
        e.startExam(sc.nextInt());
    }
}