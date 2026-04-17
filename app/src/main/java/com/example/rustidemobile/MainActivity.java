package com.example.rustidemobile;

import androidx.appcompat.app.AppCompatActivity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.Html;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import android.widget.MultiAutoCompleteTextView;

public class MainActivity extends AppCompatActivity {

    private MultiAutoCompleteTextView codeInputEditText;
    private TextView outputTextView;
    private Button runCodeButton;
    private Button exampleButton;

    // Расширенный список ключевых слов и макросов Rust
    private static final String[] RUST_KEYWORDS = {
            "if", "else", "match", "loop", "while", "for", "in", "break", "continue", "return",
            "let", "mut", "const", "static", "type", "struct", "enum", "union",
            "pub", "mod", "crate", "super", "Self", "self", "use", "as",
            "impl", "trait", "where", "move", "ref", "dyn", "box", "unsafe", "extern",
            "async", "await", "gen",
            "println!", "print!", "vec!", "format!", "panic!", "assert!", "eprintln!",
            "true", "false"
    };

    // Вспомогательный класс для хранения "памяти" программы
    private static class Memory {
        HashMap<String, Integer> intVars = new HashMap<>();
        HashMap<String, List<Integer>> vecVars = new HashMap<>();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        codeInputEditText = (MultiAutoCompleteTextView) findViewById(R.id.codeInputEditText);
        outputTextView = findViewById(R.id.outputTextView);
        runCodeButton = findViewById(R.id.runCodeButton);
        exampleButton = findViewById(R.id.exampleButton);

        setupSyntaxHighlighting();

        // Автодополнение (IntelliSense)
        String[] suggestions = {
                "fn main() {\n    \n}", "let", "mut", "println!(\"\",);", "vec![]",
                "if", "else", "match", "loop", "while", "for", "in", "break", "continue",
                "return", "struct", "enum", "impl", "trait", "use", "mod", "pub",
                "async", "await", "true", "false"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, suggestions);
        codeInputEditText.setAdapter(adapter);
        codeInputEditText.setTokenizer(new MultiAutoCompleteTextView.CommaTokenizer());
        codeInputEditText.setThreshold(1);

        runCodeButton.setOnClickListener(v -> runSimulatedCompiler());
        exampleButton.setOnClickListener(v -> insertExampleCode());
    }

    private void setupSyntaxHighlighting() {
        codeInputEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable editable) {
                highlightRustSyntax(editable);
                codeInputEditText.setBackgroundColor(Color.parseColor("#252526"));
            }
        });
    }

    private void highlightRustSyntax(Editable editable) {
        clearSpans(editable);
        String text = editable.toString();

        for (String keyword : RUST_KEYWORDS) {
            Pattern pattern = Pattern.compile("\\b" + Pattern.quote(keyword) + "\\b");
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                editable.setSpan(new ForegroundColorSpan(0xFFDCDCAA), matcher.start(), matcher.end(), 0);
            }
        }

        Matcher commentMatcher = Pattern.compile("//[^\n]*").matcher(text);
        while (commentMatcher.find()) {
            editable.setSpan(new ForegroundColorSpan(0xFF6A9955), commentMatcher.start(), commentMatcher.end(), 0);
        }

        Matcher stringMatcher = Pattern.compile("\"[^\"\\\\]*(\\\\.[^\"\\\\]*)*\"").matcher(text);
        while (stringMatcher.find()) {
            editable.setSpan(new ForegroundColorSpan(0xFFCE9178), stringMatcher.start(), stringMatcher.end(), 0);
        }
    }

    private void clearSpans(Editable editable) {
        for (ForegroundColorSpan span : editable.getSpans(0, editable.length(), ForegroundColorSpan.class)) {
            editable.removeSpan(span);
        }
    }

    private void insertExampleCode() {
        String example = "fn main() {\n    let x = 5;\n    let mut i = 0;\n    while i < x {\n        println!(\"Итерация: {}\", i);\n        i = i + 1;\n    }\n    let arr = vec![10, 20, 30];\n    println!(\"Первый элемент: {}\", arr[0]);\n}";
        codeInputEditText.setText(example);
        outputTextView.setText(Html.fromHtml("<font color='#6A9955'>📋 Вставлен пример с циклами и вектором. Нажми 'Выполнить'.</font>"));
    }

    private void runSimulatedCompiler() {
        String code = codeInputEditText.getText().toString().trim();
        StringBuilder output = new StringBuilder();

        codeInputEditText.setBackgroundColor(Color.parseColor("#252526"));

        if (code.isEmpty()) {
            showError("❌ Ошибка: Файл пуст.");
            return;
        }
        if (!code.contains("fn main")) {
            showError("❌ Ошибка компиляции: не найдена функция `main`.");
            markError();
            return;
        }
        if (countChar(code, '{') != countChar(code, '}')) {
            showError("❌ Ошибка: несоответствие фигурных скобок.");
            markError();
            return;
        }

        Memory memory = new Memory();
        String[] lines = code.split("\n");
        output.append("<font color='#4FC3F7'><b>🦀 Компиляция успешна! Выполнение:</b></font><br>");

        boolean insideMain = false;
        final int MAX_LOOP_ITERATIONS = 10;

        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            String line = lines[lineIndex].trim();
            if (line.isEmpty() || line.startsWith("//")) continue;

            if (line.contains("fn main")) {
                insideMain = true;
                output.append("▶ Вход в `main()`<br>");
                continue;
            }
            if (!insideMain) continue;

            // --- Цикл loop ---
            if (line.equals("loop {")) {
                output.append("  🔁 Начало цикла `loop`<br>");
                int nested = 1;
                int endIdx = -1;
                for (int j = lineIndex + 1; j < lines.length; j++) {
                    String l = lines[j].trim();
                    nested += countChar(l, '{') - countChar(l, '}');
                    if (nested == 0) { endIdx = j; break; }
                }
                if (endIdx != -1) {
                    for (int iter = 0; iter < MAX_LOOP_ITERATIONS; iter++) {
                        boolean hasBreak = false;
                        for (int k = lineIndex + 1; k < endIdx; k++) {
                            String inner = lines[k].trim();
                            if (inner.equals("break;")) { hasBreak = true; break; }
                            executeLine(inner, memory, output);
                        }
                        if (hasBreak) {
                            output.append("    ⏹ Выход по `break`<br>");
                            break;
                        }
                        if (iter == MAX_LOOP_ITERATIONS - 1)
                            output.append("    ⚠️ Лимит итераций достигнут.<br>");
                    }
                    lineIndex = endIdx;
                }
                continue;
            }

            // --- Цикл while ---
            Matcher whileMatcher = Pattern.compile("while\\s+(.+)\\s*\\{").matcher(line);
            if (whileMatcher.find()) {
                String cond = whileMatcher.group(1).trim();
                output.append("  🔁 Цикл `while ").append(cond).append("`<br>");
                int nested = 1;
                int endIdx = -1;
                for (int j = lineIndex + 1; j < lines.length; j++) {
                    String l = lines[j].trim();
                    nested += countChar(l, '{') - countChar(l, '}');
                    if (nested == 0) { endIdx = j; break; }
                }
                if (endIdx != -1) {
                    for (int iter = 0; iter < MAX_LOOP_ITERATIONS; iter++) {
                        if (!evaluateCondition(cond, memory)) break;
                        for (int k = lineIndex + 1; k < endIdx; k++) {
                            String inner = lines[k].trim();
                            if (inner.equals("break;")) { iter = MAX_LOOP_ITERATIONS; break; }
                            executeLine(inner, memory, output);
                        }
                    }
                    lineIndex = endIdx;
                }
                continue;
            }

            // --- Цикл for i in 0..N ---
            Matcher forMatcher = Pattern.compile("for\\s+(\\w+)\\s+in\\s+(\\d+)\\.\\.(\\d+)\\s*\\{").matcher(line);
            if (forMatcher.find()) {
                String var = forMatcher.group(1);
                int start = Integer.parseInt(forMatcher.group(2));
                int end = Integer.parseInt(forMatcher.group(3));
                output.append("  🔁 Цикл `for ").append(var).append(" in ").append(start).append("..").append(end).append("`<br>");
                int nested = 1;
                int endIdx = -1;
                for (int j = lineIndex + 1; j < lines.length; j++) {
                    String l = lines[j].trim();
                    nested += countChar(l, '{') - countChar(l, '}');
                    if (nested == 0) { endIdx = j; break; }
                }
                if (endIdx != -1) {
                    for (int i = start; i < end; i++) {
                        memory.intVars.put(var, i);
                        for (int k = lineIndex + 1; k < endIdx; k++) {
                            String inner = lines[k].trim();
                            if (inner.equals("break;")) { i = end; break; }
                            executeLine(inner, memory, output);
                        }
                    }
                    lineIndex = endIdx;
                }
                continue;
            }

            // --- Вектор vec![...] ---
            Matcher vecMatcher = Pattern.compile("let\\s+(mut\\s+)?(\\w+)\\s*=\\s*vec!\\[([^\\]]+)\\];").matcher(line);
            if (vecMatcher.find()) {
                String varName = vecMatcher.group(2);
                String elems = vecMatcher.group(3).trim();
                List<Integer> list = new ArrayList<>();
                for (String e : elems.split(",")) {
                    try {
                        list.add(evaluateExpr(e.trim(), memory));
                    } catch (Exception ex) {
                        output.append("  ⚠ Ошибка в элементе вектора: ").append(e).append("<br>");
                    }
                }
                memory.vecVars.put(varName, list);
                output.append("  📦 Вектор <font color='#DCDCAA'>").append(varName)
                        .append("</font> = [").append(elems).append("]<br>");
                continue;
            }

            // Обычная строка
            executeLine(line, memory, output);
        }

        output.append("<br><font color='#6A9955'>✅ Программа завершена.</font>");
        outputTextView.setText(Html.fromHtml(output.toString(), Html.FROM_HTML_MODE_LEGACY));
    }

    // Выполнение одной строки (let, println, присваивание)
    private void executeLine(String line, Memory mem, StringBuilder out) {
        // let x = ...;
        Matcher let = Pattern.compile("let\\s+(mut\\s+)?(\\w+)\\s*=\\s*([^;]+);").matcher(line);
        if (let.find()) {
            String name = let.group(2);
            String expr = let.group(3).trim();
            if (expr.startsWith("vec!")) return;
            try {
                int val = evaluateExpr(expr, mem);
                mem.intVars.put(name, val);
                out.append("  📌 ").append(name).append(" = ").append(val).append("<br>");
            } catch (Exception e) {
                out.append("  ⚠ Не удалось вычислить '").append(expr).append("'<br>");
            }
            return;
        }

        // println!("...", ...);
        Matcher print = Pattern.compile("println!\\(\"([^\"]*)\"(,\\s*(.+))?\\);").matcher(line);
        if (print.find()) {
            String text = print.group(1);
            String arg = print.group(3);
            if (arg != null) {
                arg = arg.trim();
                if (mem.intVars.containsKey(arg))
                    text = text.replace("{}", mem.intVars.get(arg).toString());
                else
                    text = text.replace("{}", "?");
            }
            out.append("  🖨 Вывод: \"").append(text).append("\"<br>");
            return;
        }

        // Присваивание x = ...;
        Matcher assign = Pattern.compile("(\\w+)\\s*=\\s*([^;]+);").matcher(line);
        if (assign.find() && !line.startsWith("let")) {
            String name = assign.group(1);
            String expr = assign.group(2);
            try {
                int val = evaluateExpr(expr, mem);
                mem.intVars.put(name, val);
                out.append("  🔄 ").append(name).append(" = ").append(val).append("<br>");
            } catch (Exception e) {
                out.append("  ⚠ Ошибка в выражении '").append(expr).append("'<br>");
            }
        }
    }

    // Вычисление выражения с учётом int и vec[idx]
    private int evaluateExpr(String expr, Memory mem) throws Exception {
        expr = expr.replaceAll("\\s+", "");
        // Доступ к элементу вектора vec[0]
        Matcher vecAcc = Pattern.compile("(\\w+)\\[(\\d+)\\]").matcher(expr);
        if (vecAcc.find()) {
            String vecName = vecAcc.group(1);
            int idx = Integer.parseInt(vecAcc.group(2));
            List<Integer> vec = mem.vecVars.get(vecName);
            if (vec == null) throw new Exception("Вектор не найден");
            if (idx < 0 || idx >= vec.size()) throw new Exception("Индекс вне границ");
            return vec.get(idx);
        }
        // Замена переменных
        for (String var : mem.intVars.keySet())
            expr = expr.replace(var, mem.intVars.get(var).toString());
        if (expr.matches(".*[a-zA-Z].*")) throw new Exception("Неизвестная переменная");
        // Операции
        if (expr.contains("+")) {
            String[] p = expr.split("\\+");
            return Integer.parseInt(p[0]) + Integer.parseInt(p[1]);
        }
        if (expr.contains("-")) {
            String[] p = expr.split("-");
            return Integer.parseInt(p[0]) - Integer.parseInt(p[1]);
        }
        if (expr.contains("*")) {
            String[] p = expr.split("\\*");
            return Integer.parseInt(p[0]) * Integer.parseInt(p[1]);
        }
        if (expr.contains("/")) {
            String[] p = expr.split("/");
            return Integer.parseInt(p[0]) / Integer.parseInt(p[1]);
        }
        return Integer.parseInt(expr);
    }

    // Вычисление условия (>, <, ==)
    private boolean evaluateCondition(String cond, Memory mem) {
        cond = cond.replaceAll("\\s+", "");
        for (String var : mem.intVars.keySet())
            cond = cond.replace(var, mem.intVars.get(var).toString());
        if (cond.contains(">")) {
            String[] p = cond.split(">");
            return Integer.parseInt(p[0]) > Integer.parseInt(p[1]);
        }
        if (cond.contains("<")) {
            String[] p = cond.split("<");
            return Integer.parseInt(p[0]) < Integer.parseInt(p[1]);
        }
        if (cond.contains("==")) {
            String[] p = cond.split("==");
            return Integer.parseInt(p[0]) == Integer.parseInt(p[1]);
        }
        return false;
    }

    private int countChar(String s, char c) {
        int cnt = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == c) cnt++;
        return cnt;
    }

    private void showError(String msg) {
        outputTextView.setText(Html.fromHtml("<font color='#F44747'>" + msg + "</font>", Html.FROM_HTML_MODE_LEGACY));
    }

    private void markError() {
        codeInputEditText.setBackgroundColor(Color.parseColor("#3A1F1F"));
    }
}