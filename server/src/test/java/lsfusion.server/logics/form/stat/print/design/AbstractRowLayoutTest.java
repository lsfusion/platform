package lsfusion.server.logics.form.stat.print.design;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AbstractRowLayoutTest {

    // 30 columns of a number ask for more than the 802 points of a page
    @Test
    public void elementWiderThanRowTakesWholeRow() {
        List<Element> elements = new ArrayList<>();
        elements.add(new Element(30, 200));
        elements.add(new Element(900, 1500));
        elements.add(new Element(30, 200));

        assertEquals(3, AbstractRowLayout.doLayout(elements, 802));
        for (int i = 0; i < 3; i++)
            assertEquals(i + " 0 802", elements.get(i).toString());
    }

    // more than 20 elements are laid out by another algorithm : the first row was taken for an empty one there, and the rest got into too few rows
    @Test
    public void restIsBalancedAfterWideElement() {
        List<Element> elements = new ArrayList<>();
        elements.add(new Element(900, 1500));
        for (int i = 0; i < 30; i++)
            elements.add(new Element(30, 200));

        assertEquals(3, AbstractRowLayout.doLayout(elements, 802));
        assertEquals("0 0 802", elements.get(0).toString());
        for (Element element : elements)
            assertTrue(element.toString(), element.width >= 50);
    }

    private static class Element implements AbstractRowLayoutElement {
        private final int minimumWidth;
        private final int preferredWidth;
        private int left;
        private int width;
        private int row;

        private Element(int minimumWidth, int preferredWidth) {
            this.minimumWidth = minimumWidth;
            this.preferredWidth = preferredWidth;
        }

        public int getMinimumWidth() { return minimumWidth; }
        public int getPreferredWidth() { return preferredWidth; }
        public void setLeft(int left) { this.left = left; }
        public void setWidth(int width) { this.width = width; }
        public void setRow(int row) { this.row = row; }

        @Override
        public String toString() { return row + " " + left + " " + width; }
    }
}
