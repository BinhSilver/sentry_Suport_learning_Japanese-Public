package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.KanjiDetailDTO;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service nạp dữ liệu nét vẽ từ bộ KanjiVG và cung cấp cho API.
 */
@Service
public class KanjiStrokeService {

    private static final Logger log = LoggerFactory.getLogger(KanjiStrokeService.class);
    private static final String KVG_NAMESPACE = "http://kanjivg.tagaini.net";

    private final Resource kanjivgResource;
    private final Map<String, KanjiStrokeData> cache = new ConcurrentHashMap<>();

    public KanjiStrokeService(@Value("classpath:kanjivg/kanjivg.xml") Resource kanjivgResource) {
        this.kanjivgResource = kanjivgResource;
    }

    @PostConstruct
    void init() {
        if (kanjivgResource == null || !kanjivgResource.exists()) {
            log.warn("Không tìm thấy file kanjivg.xml trong classpath, bỏ qua việc nạp dữ liệu kanji.");
            return;
        }

        try (InputStream inputStream = kanjivgResource.getInputStream()) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            try {
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            } catch (IllegalArgumentException ignored) {
                log.debug("Trình phân tích XML không hỗ trợ cấu hình an toàn ngoài DTD/schema");
            }

            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(inputStream);
            document.getDocumentElement().normalize();

            NodeList kanjiNodes = document.getElementsByTagName("kanji");
            for (int i = 0; i < kanjiNodes.getLength(); i++) {
                Node node = kanjiNodes.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                KanjiStrokeData data = parseKanjiNode((Element) node);
                if (data != null) {
                    cache.put(data.character(), data);
                }
            }

            log.info("Đã nạp {} ký tự kanji từ kanjivg.xml", cache.size());
        } catch (Exception ex) {
            log.error("Không thể nạp dữ liệu KanjiVG", ex);
        }
    }

    /**
     * Lấy chi tiết nét vẽ dựa trên ký tự.
     *
     * @param character ký tự cần tra cứu
     * @return Optional chứa chi tiết, rỗng nếu không có dữ liệu
     */
    public Optional<KanjiDetailDTO> getKanjiDetail(String character) {
        if (character == null || character.isBlank()) {
            return Optional.empty();
        }

        String normalized = character.trim();
        KanjiStrokeData data = cache.get(normalized);
        if (data == null) {
            String fallback = codePointToString(normalized.codePointAt(0));
            data = cache.get(fallback);
        }

        if (data == null) {
            return Optional.empty();
        }

        KanjiDetailDTO dto = new KanjiDetailDTO();
        dto.setCharacter(data.character());
        dto.setStrokeCount(data.strokes().size());
        dto.setRadical(data.radical());
        dto.setComponents(data.components());
        dto.setStrokes(data.strokes());

        return Optional.of(dto);
    }

    private KanjiStrokeData parseKanjiNode(Element kanjiElement) {
        String id = kanjiElement.getAttribute("id");
        if (id == null || !id.contains("_")) {
            return null;
        }

        String hexCode = id.substring(id.lastIndexOf('_') + 1);
        String character = codePointToString(parseHex(hexCode));
        if (character == null) {
            return null;
        }

        Element firstGroup = getFirstGroup(kanjiElement);
        if (firstGroup == null) {
            return null;
        }

        List<String> strokes = extractStrokes(firstGroup);
        if (strokes.isEmpty()) {
            return null;
        }

        String radical = firstGroup.getAttributeNS(KVG_NAMESPACE, "radical");
        if (radical == null || radical.isBlank()) {
            radical = firstGroup.getAttributeNS(KVG_NAMESPACE, "element");
        }

        List<String> components = extractComponents(firstGroup, character);

        return new KanjiStrokeData(character, strokes, radical, components);
    }

    private Element getFirstGroup(Element kanjiElement) {
        NodeList childNodes = kanjiElement.getElementsByTagName("g");
        for (int i = 0; i < childNodes.getLength(); i++) {
            Node node = childNodes.item(i);
            if (node.getParentNode() == kanjiElement && node.getNodeType() == Node.ELEMENT_NODE) {
                return (Element) node;
            }
        }
        return null;
    }

    private List<String> extractStrokes(Element groupElement) {
        NodeList pathNodes = groupElement.getElementsByTagName("path");
        List<String> strokes = new ArrayList<>(pathNodes.getLength());
        for (int i = 0; i < pathNodes.getLength(); i++) {
            Node node = pathNodes.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            Element path = (Element) node;
            String d = path.getAttribute("d");
            if (d != null && !d.isBlank()) {
                strokes.add(d);
            }
        }
        return Collections.unmodifiableList(strokes);
    }

    private List<String> extractComponents(Element groupElement, String character) {
        Set<String> components = new HashSet<>();
        collectComponents(groupElement, components, character);
        if (components.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> ordered = new ArrayList<>(components);
        Collections.sort(ordered);
        return Collections.unmodifiableList(ordered);
    }

    private void collectComponents(Element element, Set<String> components, String character) {
        if (element == null) {
            return;
        }
        String name = element.getAttributeNS(KVG_NAMESPACE, "element");
        if (name != null && !name.isBlank() && !name.equals(character)) {
            components.add(name);
        }
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE && "g".equals(child.getNodeName())) {
                collectComponents((Element) child, components, character);
            }
        }
    }

    private int parseHex(String hex) {
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException ex) {
            log.debug("Không thể parse mã hex {}", hex, ex);
            return -1;
        }
    }

    private String codePointToString(int codePoint) {
        if (codePoint < 0) {
            return null;
        }
        return new String(Character.toChars(codePoint));
    }

    private record KanjiStrokeData(
            String character,
            List<String> strokes,
            String radical,
            List<String> components
    ) {
    }
}


