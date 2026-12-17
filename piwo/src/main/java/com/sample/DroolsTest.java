package com.sample;

import org.kie.api.KieServices;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;

import javax.swing.*;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DroolsTest {

    private Map<String, String> texts = new HashMap<>();

    public DroolsTest() {
        try {
            InputStream is = DroolsTest.class.getResourceAsStream("/messages.json");
            if (is != null) {
                String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                is.close();
                new JsonFlattener(json, texts).parse();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static final void main(String[] args) {
        try {
            KieServices ks = KieServices.Factory.get();
            KieContainer kContainer = ks.getKieClasspathContainer();
            KieSession kSession = kContainer.newKieSession("ksession-rules");

            kSession.setGlobal("gui", new DroolsTest());
            kSession.fireAllRules();
            kSession.dispose();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private String txt(String key) {
        return texts.getOrDefault(key, key);
    }

    public String ask(String questionKey, String optionPrefix, List<String> options, String defaultOpt) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(new JLabel(txt(questionKey)));
        panel.add(Box.createVerticalStrut(8));

        ButtonGroup group = new ButtonGroup();
        List<JRadioButton> buttons = new ArrayList<>();

        for (int i = 0; i < options.size(); i++) {
            String code = options.get(i);
            JRadioButton rb = new JRadioButton(txt(optionPrefix + code));
            rb.setActionCommand(code);
            if (code.equals(defaultOpt) || (defaultOpt == null && i == 0)) {
                rb.setSelected(true);
            }
            group.add(rb);
            buttons.add(rb);
            panel.add(rb);
        }

        int res = JOptionPane.showConfirmDialog(
                null,
                panel,
                txt("ui.title"),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (res != JOptionPane.OK_OPTION) {
            System.exit(0);
        }

        for (JRadioButton rb : buttons) {
            if (rb.isSelected()) {
                return rb.getActionCommand();
            }
        }
        return options.get(0);
    }

    public List<String> askMulti(String questionKey, String optionPrefix, List<String> options) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(new JLabel(txt(questionKey)));
        panel.add(Box.createVerticalStrut(8));

        List<JCheckBox> boxes = new ArrayList<>();
        for (String code : options) {
            JCheckBox cb = new JCheckBox(txt(optionPrefix + code));
            cb.setActionCommand(code);
            boxes.add(cb);
            panel.add(cb);
        }

        int res = JOptionPane.showConfirmDialog(
                null,
                panel,
                txt("ui.title"),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (res != JOptionPane.OK_OPTION) {
            System.exit(0);
        }

        List<String> selected = new ArrayList<>();
        for (JCheckBox cb : boxes) {
            if (cb.isSelected()) {
                selected.add(cb.getActionCommand());
            }
        }
        return selected;
    }

    public void showResult(String resultKey) {
        JOptionPane.showMessageDialog(
                null,
                txt("ui.resultPrefix") + txt(resultKey),
                txt("ui.resultTitle"),
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private static class JsonFlattener {
        private final String json;
        private final Map<String, String> out;
        private int pos = 0;

        JsonFlattener(String json, Map<String, String> out) {
            this.json = json;
            this.out = out;
        }

        void parse() {
            skipWs();
            if (pos < json.length() && json.charAt(pos) == '{') {
                parseObject("");
            }
        }

        private void parseObject(String prefix) {
            pos++;
            skipWs();
            if (pos < json.length() && json.charAt(pos) == '}') {
                pos++;
                return;
            }
            while (pos < json.length()) {
                skipWs();
                String key = parseString();
                skipWs();
                if (pos < json.length() && json.charAt(pos) == ':') {
                    pos++;
                }
                skipWs();
                String fullKey = prefix.isEmpty() ? key : prefix + "." + key;
                if (pos < json.length() && json.charAt(pos) == '{') {
                    parseObject(fullKey);
                } else if (pos < json.length() && json.charAt(pos) == '"') {
                    out.put(fullKey, parseString());
                }
                skipWs();
                if (pos < json.length() && json.charAt(pos) == ',') {
                    pos++;
                } else if (pos < json.length() && json.charAt(pos) == '}') {
                    pos++;
                    break;
                }
            }
        }

        private String parseString() {
            pos++;
            StringBuilder sb = new StringBuilder();
            while (pos < json.length()) {
                char c = json.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\' && pos < json.length()) {
                    char esc = json.charAt(pos++);
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        default: sb.append(esc); break;
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        private void skipWs() {
            while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) {
                pos++;
            }
        }
    }
}