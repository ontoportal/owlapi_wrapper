package org.stanford.ncbo.owlapi.wrapper;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RdfXmlSerializationTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void dropsForbiddenControlsFromTurtleLabels() throws Exception {
        assertEquals("past  years", exportedLabel("past \\u001B years"));
    }

    @Test
    public void preservesWhitespaceAndUnicode() throws Exception {
        assertEquals("café\t水\n& 🌍", exportedLabel("café\\t水\\n& 🌍"));
    }

    @Test
    public void filtersSingleBytesAndSlicesWithoutChangingTheInput() throws Exception {
        byte[] bytes = new byte[34];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) i;
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (XmlControlFilter filter = new XmlControlFilter(output)) {
            filter.write(bytes, 1, 32);
            filter.write(0);
            filter.write('!');
            assertEquals(29, filter.getDroppedCount());
        }
        assertEquals("\t\n\r !", output.toString("UTF-8"));
        assertEquals(1, bytes[1]);
    }

    private String exportedLabel(String label) throws Exception {
        File input = folder.newFile("input.ttl");
        Files.writeString(input.toPath(),
                "@prefix owl: <http://www.w3.org/2002/07/owl#> .\n" +
                "@prefix rdfs: <http://www.w3.org/2000/01/rdf-schema#> .\n" +
                "<http://x.org/o> a owl:Ontology .\n" +
                "<http://x.org/o#A> a owl:Class ; rdfs:label \"" + label + "\" .\n");
        File output = folder.newFolder("out");
        ParserInvocation invocation = new ParserInvocation(null, output.getAbsolutePath(), input.getAbsolutePath(), false);
        assertTrue(new OntologyParser(invocation).parse());

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document doc = factory.newDocumentBuilder().parse(new File(output, "owlapi.xrdf"));
        return doc.getElementsByTagNameNS("http://www.w3.org/2000/01/rdf-schema#", "label").item(0).getTextContent();
    }
}
