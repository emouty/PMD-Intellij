package com.intellij.plugins.bodhi.pmd;

import com.intellij.plugins.bodhi.pmd.core.RuleSetScore;
import com.intellij.plugins.bodhi.pmd.core.RuleSetScoreSpec;
import com.intellij.plugins.bodhi.pmd.tree.PMDRuleSetNode;
import com.intellij.plugins.bodhi.pmd.tree.SustainabilityLeaves;
import com.intellij.testFramework.junit5.TestApplication;
import com.intellij.ui.SimpleTextAttributes;
import org.junit.jupiter.api.Test;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@TestApplication
class PMDHTMLUtilScoreTest {

    private static final RuleSetScoreSpec SPEC = RuleSetScoreSpec
            .parse("pmd-score: name=jPinpoint-score; weights=27,9,3,1,0; thresholds=0,5,10,15,25").orElseThrow();

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    @Test
    void scoreHtmlHasColoredLabelAndGrayDetails() {
        RuleSetScore score = RuleSetScore.of(SPEC, new int[]{2, 5, 20, 15, 7}, 12300).orElseThrow(); // D
        String html = PMDHTMLUtil.getScoreHtml(score);

        String label = "jPinpoint-score: D";
        String gradeColor = hex(PMDRuleSetNode.gradeColor(score.gradeIndex()));
        String gray = hex(SimpleTextAttributes.GRAYED_ATTRIBUTES.getFgColor());

        int labelAt = html.indexOf(label);
        assertTrue(labelAt > 0, html);
        assertTrue(html.lastIndexOf(gradeColor, labelAt) >= 0, "label in grade color: " + html);
        int detailsAt = html.indexOf(gray, labelAt);
        assertTrue(detailsAt > labelAt, "details in gray after label: " + html);
        assertTrue(html.indexOf("(27x2 + 9x5 + 3x20 + 1x15 = 174) / 12.3 kloc = 14.1") > detailsAt, html);
        int scaleAt = html.indexOf("A = 0 &lt; B &lt; 5 ≤ C &lt; 10 ≤ <span style='border: 1px solid " + gray);
        assertTrue(scaleAt > detailsAt, "current grade framed: " + html);
        assertTrue(html.indexOf(";'>D</span> &lt; 15 ≤ E &lt; 25 ≤ F", scaleAt) > scaleAt, html);
        assertEquals(1, count(html, "border:"), "one framed current grade");
    }

    private static final RuleSetScoreSpec SUSTAINABILITY = RuleSetScoreSpec
            .parseSustainability("pmd-sustainability: weights=9,3,1").orElseThrow();

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    private static String base64Of(String resource) throws IOException {
        try (InputStream in = SustainabilityLeaves.class.getResourceAsStream(resource)) {
            return Base64.getEncoder().encodeToString(in.readAllBytes());
        }
    }

    @Test
    void sustainabilityHtmlHasColoredLabelWithLeavesAndGrayDetails() throws IOException {
        RuleSetScore score = RuleSetScore.of(SUSTAINABILITY, new int[]{3, 10, 10}, 12300).orElseThrow(); // 5.4 -> level 2
        String html = PMDHTMLUtil.getSustainabilityHtml(score, false);

        int labelAt = html.indexOf("Sustainability-score:");
        assertTrue(labelAt > 0, html);
        assertTrue(html.lastIndexOf(hex(SustainabilityLeaves.labelColor(2)), labelAt) >= 0, "label in leaf color: " + html);
        String gray = hex(SimpleTextAttributes.GRAYED_ATTRIBUTES.getFgColor());
        int detailsAt = html.indexOf(gray, labelAt);
        assertTrue(detailsAt > labelAt, "details in gray after label: " + html);
        assertTrue(html.indexOf("(9x3 + 3x10 + 1x10 = 67) / 12.3 kloc = 5.4") > detailsAt, html);
        // label: 1 leaf of level 2; scale: 3+2+1+1+2+3 leaves
        assertEquals(1 + 12, count(html, "<img"));
        assertEquals(1, count(html, "border:"), "one framed current level");
        assertTrue(html.contains(base64Of(SustainabilityLeaves.svgResource(2, false))));
        assertTrue(html.contains(base64Of(SustainabilityLeaves.svgResource(5, false))));
    }

    @Test
    void sustainabilityHtmlUsesDarkLeavesInDarkTheme() throws IOException {
        RuleSetScore score = RuleSetScore.of(SUSTAINABILITY, new int[]{3, 10, 10}, 12300).orElseThrow();
        String html = PMDHTMLUtil.getSustainabilityHtml(score, true);
        assertTrue(html.contains(base64Of(SustainabilityLeaves.svgResource(2, true))));
        assertFalse(html.contains(base64Of(SustainabilityLeaves.svgResource(2, false))));
    }

    @Test
    void scoreDetailsHtmlShowsScoreBeforeSustainability() {
        RuleSetScore score = RuleSetScore.of(SPEC, new int[]{2, 5, 20, 15, 7}, 12300).orElseThrow();
        RuleSetScore sustainability = RuleSetScore.of(SUSTAINABILITY, new int[]{3, 10, 10}, 12300).orElseThrow();
        String html = PMDHTMLUtil.getScoreDetailsHtml(null, Optional.of(score), Optional.of(sustainability));
        int scoreAt = html.indexOf("jPinpoint-score: D");
        assertTrue(scoreAt >= 0, html);
        assertTrue(html.indexOf("Sustainability-score:") > scoreAt, html);
    }

    @Test
    void scoreDetailsHtmlWithOnlySustainability() {
        RuleSetScore sustainability = RuleSetScore.of(SUSTAINABILITY, new int[]{3, 10, 10}, 12300).orElseThrow();
        String html = PMDHTMLUtil.getScoreDetailsHtml(null, Optional.empty(), Optional.of(sustainability));
        assertTrue(html.contains("Sustainability-score:"), html);
        assertFalse(html.contains("jPinpoint-score"), html);
    }

    @Test
    void legendLeavesAreGrayLabelLeavesInColor() {
        RuleSetScore score = RuleSetScore.of(SUSTAINABILITY, new int[]{3, 10, 10}, 12300).orElseThrow(); // level 2
        String html = PMDHTMLUtil.getSustainabilityHtml(score, false);
        assertEquals(12, count(html, "grayscale"), "only the 12 legend leaves are gray");
        String label = html.substring(0, html.indexOf("</div>"));
        assertFalse(label.contains("grayscale"), "label leaves in color: " + label);
    }

    private static PMDRuleSetNode ruleSetNode(String name, RuleSetScoreSpec score, RuleSetScoreSpec sustainability) {
        PMDRuleSetNode node = new PMDRuleSetNode(name);
        node.setScoreInput(score, sustainability, 1000);
        node.calculateCounts();
        return node;
    }

    @Test
    void ruleSetScoresHtmlWithoutLegendAndCalculation() {
        String html = PMDHTMLUtil.getRuleSetScoresHtml(java.util.List.of(
                ruleSetNode("jpinpoint-java-rules", SPEC, SUSTAINABILITY),
                ruleSetNode("jpinpoint-kotlin-rules", null, SUSTAINABILITY)));
        int javaAt = html.indexOf("jpinpoint-java-rules");
        int kotlinAt = html.indexOf("jpinpoint-kotlin-rules");
        assertTrue(javaAt >= 0 && kotlinAt > javaAt, html);
        int scoreAt = html.indexOf("jPinpoint-score: A");
        assertTrue(scoreAt > javaAt && scoreAt < kotlinAt, html);
        assertEquals(2, count(html, "Sustainability-score:"), html);
        assertFalse(html.contains("kloc"), "no calculation: " + html);
        assertFalse(html.contains("<strong>"), "rule set name not bold: " + html);
        assertFalse(html.contains("&lt;"), "no legend: " + html);
        assertFalse(html.contains("border:"), "no legend: " + html);
    }

    @Test
    void ruleSetScoresHtmlSkipsRuleSetsWithoutScore() {
        String html = PMDHTMLUtil.getRuleSetScoresHtml(java.util.List.of(
                ruleSetNode("other-rules", null, null),
                ruleSetNode("jpinpoint-java-rules", SPEC, null)));
        assertFalse(html.contains("other-rules"), html);
        assertTrue(html.contains("jpinpoint-java-rules"), html);
        assertEquals("", PMDHTMLUtil.getRuleSetScoresHtml(java.util.List.of(ruleSetNode("other-rules", null, null))));
    }

    @Test
    void scoreDetailsHtmlStartsWithPlainRuleSetDescription() {
        RuleSetScore score = RuleSetScore.of(SPEC, new int[]{2, 5, 20, 15, 7}, 12300).orElseThrow();
        String html = PMDHTMLUtil.getScoreDetailsHtml("Rules for <performance> & sustainability.",
                Optional.of(score), Optional.empty());
        String description = "<p>Rules for &lt;performance&gt; &amp; sustainability.</p>";
        int descriptionAt = html.indexOf(description);
        assertTrue(descriptionAt >= 0, html);
        assertTrue(descriptionAt < html.indexOf("jPinpoint-score: D"), "description first: " + html);
        assertFalse(html.startsWith("<p style") || html.contains("<strong>"), html);
    }

    @Test
    void scoreDetailsHtmlWithoutDescription() {
        RuleSetScore score = RuleSetScore.of(SPEC, new int[]{2, 5, 20, 15, 7}, 12300).orElseThrow();
        assertTrue(PMDHTMLUtil.getScoreDetailsHtml("", Optional.of(score), Optional.empty()).startsWith("<div class=\"title\""));
    }
}
