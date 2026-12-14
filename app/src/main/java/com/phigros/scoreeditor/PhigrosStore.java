package com.phigros.scoreeditor;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

final class PhigrosStore {
    private static final byte[] KEY = hex(
        "627ff1942185e011c815e81e639b9a00001c766b826c29bd96578589f19a6fd6");
    private static final byte[] IV = hex("be56167f83da3befeff81861a5c5f3cd");
    private static final String UNITY_SESSION_COUNT = "unity.player_session_count";
    private static final String UNITY_SESSION_ID = "unity.player_sessionid";
    private static final Pattern SCORE = Pattern.compile("(\\\"s\\\"\\s*:\\s*)[^,}]+");
    private static final Pattern ACC = Pattern.compile("(\\\"a\\\"\\s*:\\s*)[^,}]+");
    private static final Pattern FC = Pattern.compile("(\\\"c\\\"\\s*:\\s*)[^,}]+");
    private static final Pattern READ_SCORE = Pattern.compile("\"s\"\\s*:\\s*([0-9]+)");
    private static final Pattern READ_ACC = Pattern.compile("\"a\"\\s*:\\s*([0-9.]+)");
    private static final Pattern READ_FC = Pattern.compile("\"c\"\\s*:\\s*([01])");

    Document load(File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setExpandEntityReferences(false);
        try {
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        } catch (Exception ignored) {
        }
        Document document = factory.newDocumentBuilder().parse(file);
        decryptDocument(document);
        return document;
    }

    List<ScoreRecord> records(Document document) {
        List<ScoreRecord> records = new ArrayList<>();
        NodeList nodes = document.getElementsByTagName("string");
        for (int index = 0; index < nodes.getLength(); index++) {
            Element element = (Element) nodes.item(index);
            String key = element.getAttribute("name");
            int recordAt = key.indexOf(".0.Record.");
            if (recordAt <= 0) {
                continue;
            }
            String value = element.getTextContent();
            Matcher score = READ_SCORE.matcher(value);
            Matcher accuracy = READ_ACC.matcher(value);
            Matcher fc = READ_FC.matcher(value);
            if (!score.find() || !accuracy.find() || !fc.find()) {
                continue;
            }
            String prefix = key.substring(0, recordAt);
            int artistAt = prefix.lastIndexOf('.');
            String song = artistAt > 0 ? prefix.substring(0, artistAt) : prefix;
            String artist = artistAt > 0 ? prefix.substring(artistAt + 1) : "未知作者";
            String difficulty = key.substring(recordAt + ".0.Record.".length());
            try {
                records.add(new ScoreRecord(
                    key,
                    prefix,
                    song,
                    artist,
                    difficulty,
                    Integer.parseInt(score.group(1)),
                    Double.parseDouble(accuracy.group(1)),
                    Integer.parseInt(fc.group(1)),
                    value
                ));
            } catch (NumberFormatException ignored) {
            }
        }
        Collections.sort(records, Comparator
            .comparing((ScoreRecord record) -> record.song, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(record -> record.difficulty, String.CASE_INSENSITIVE_ORDER));
        return records;
    }

    void updateRecord(Document document, ScoreRecord record, int score, String accuracy, boolean fullCombo) {
        Element target = findString(document, record.key);
        if (target == null) {
            throw new IllegalArgumentException("目标成绩已不存在，请刷新后重试。");
        }
        if (!record.rawValue.equals(target.getTextContent())) {
            throw new IllegalStateException("这条成绩已变化，请刷新后再编辑。");
        }
        String updated = replaceCapture(SCORE, target.getTextContent(), String.valueOf(score));
        updated = replaceCapture(ACC, updated, accuracy);
        updated = replaceCapture(FC, updated, fullCombo ? "1" : "0");
        setText(target, updated);
    }

    void writeEncrypted(Document document, File output) throws Exception {
        // Encrypt a separate tree so retries cannot double-encrypt the live document.
        Document copy = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        copy.appendChild(copy.importNode(document.getDocumentElement(), true));
        encryptDocument(copy);
        TransformerFactory factory = TransformerFactory.newInstance();
        Transformer transformer = factory.newTransformer();
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "no");
        transformer.transform(new DOMSource(copy), new StreamResult(output));
    }

    private void decryptDocument(Document document) {
        NodeList strings = document.getElementsByTagName("string");
        for (int index = 0; index < strings.getLength(); index++) {
            Element element = (Element) strings.item(index);
            DecodedText name = decryptOrDecode(element.getAttribute("name"));
            element.setAttribute("name", name.value);
            if (name.encrypted) {
                setText(element, decryptOrDecode(element.getTextContent()).value);
            } else {
                setText(element, percentDecode(element.getTextContent()));
            }
        }
        NodeList ints = document.getElementsByTagName("int");
        for (int index = 0; index < ints.getLength(); index++) {
            Element element = (Element) ints.item(index);
            element.setAttribute("name", percentDecode(element.getAttribute("name")));
        }
    }

    private void encryptDocument(Document document) throws Exception {
        NodeList strings = document.getElementsByTagName("string");
        for (int index = 0; index < strings.getLength(); index++) {
            Element element = (Element) strings.item(index);
            String name = element.getAttribute("name");
            if (UNITY_SESSION_COUNT.equals(name) || UNITY_SESSION_ID.equals(name)) {
                element.setAttribute("name", percentEncode(name));
            } else {
                String value = element.getTextContent();
                element.setAttribute("name", encrypt(name));
                setText(element, encrypt(value == null ? "" : value));
            }
        }
        NodeList ints = document.getElementsByTagName("int");
        for (int index = 0; index < ints.getLength(); index++) {
            Element element = (Element) ints.item(index);
            element.setAttribute("name", percentEncode(element.getAttribute("name")));
        }
    }

    private static Element findString(Document document, String name) {
        NodeList nodes = document.getElementsByTagName("string");
        for (int index = 0; index < nodes.getLength(); index++) {
            Element element = (Element) nodes.item(index);
            if (name.equals(element.getAttribute("name"))) {
                return element;
            }
        }
        return null;
    }

    private static String replaceCapture(Pattern pattern, String input, String value) {
        Matcher matcher = pattern.matcher(input);
        if (!matcher.find()) {
            throw new IllegalArgumentException("成绩格式异常，已取消修改。");
        }
        return input.substring(0, matcher.start()) + matcher.group(1) + value + input.substring(matcher.end());
    }

    private static void setText(Element element, String value) {
        while (element.hasChildNodes()) {
            element.removeChild(element.getFirstChild());
        }
        if (value != null && !value.isEmpty()) {
            element.appendChild(element.getOwnerDocument().createTextNode(value));
        }
    }

    private static DecodedText decryptOrDecode(String input) {
        String decoded = percentDecode(input);
        try {
            byte[] encrypted = Base64.getDecoder().decode(decoded);
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new IvParameterSpec(IV));
            return new DecodedText(new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8), true);
        } catch (Exception ignored) {
            return new DecodedText(decoded, false);
        }
    }

    private static String encrypt(String value) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new IvParameterSpec(IV));
        return percentEncode(Base64.getEncoder().encodeToString(
            cipher.doFinal(value.getBytes(StandardCharsets.UTF_8))
        ));
    }

    private static String percentDecode(String input) {
        if (input == null || input.indexOf('%') < 0) {
            return input == null ? "" : input;
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        for (int index = 0; index < input.length();) {
            char current = input.charAt(index);
            if (current == '%' && index + 2 < input.length()) {
                int high = Character.digit(input.charAt(index + 1), 16);
                int low = Character.digit(input.charAt(index + 2), 16);
                if (high >= 0 && low >= 0) {
                    output.write((high << 4) + low);
                    index += 3;
                    continue;
                }
            }
            int codePoint = input.codePointAt(index);
            byte[] bytes = new String(Character.toChars(codePoint)).getBytes(StandardCharsets.UTF_8);
            output.write(bytes, 0, bytes.length);
            index += Character.charCount(codePoint);
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String percentEncode(String input) {
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        StringBuilder output = new StringBuilder(bytes.length * 3);
        for (byte raw : bytes) {
            int value = raw & 0xff;
            if (value >= 'A' && value <= 'Z'
                || value >= 'a' && value <= 'z'
                || value >= '0' && value <= '9'
                || value == '-' || value == '_' || value == '.' || value == '~') {
                output.append((char) value);
            } else {
                output.append('%');
                output.append(Character.toUpperCase(Character.forDigit(value >> 4, 16)));
                output.append(Character.toUpperCase(Character.forDigit(value & 0xf, 16)));
            }
        }
        return output.toString();
    }

    private static byte[] hex(String value) {
        byte[] output = new byte[value.length() / 2];
        for (int index = 0; index < output.length; index++) {
            output[index] = (byte) Integer.parseInt(value.substring(index * 2, index * 2 + 2), 16);
        }
        return output;
    }

    private static final class DecodedText {
        final String value;
        final boolean encrypted;

        DecodedText(String value, boolean encrypted) {
            this.value = value;
            this.encrypted = encrypted;
        }
    }
}
