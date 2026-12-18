package lsfusion.client.form.property.cell.classes.controller;

import lsfusion.client.ClientResourceBundle;
import lsfusion.client.base.SwingUtils;
import lsfusion.client.base.view.ClientColorUtils;
import lsfusion.client.base.view.SwingDefaults;
import lsfusion.client.form.design.ClientComponent;
import lsfusion.client.form.event.KeyStrokes;
import lsfusion.client.form.property.cell.controller.PropertyTableCellEditor;
import lsfusion.client.form.property.table.view.AsyncChangeInterface;
import lsfusion.client.form.property.table.view.ClientPropertyTableEditorComponent;

import javax.swing.*;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.EventObject;

import static lsfusion.client.base.view.SwingDefaults.getTableCellMargins;
import static lsfusion.client.form.property.cell.classes.controller.TextFieldPropertyEditor.modifyInsertString;


@SuppressWarnings({"FieldCanBeLocal"})
public class TextPropertyEditor extends JScrollPane implements PropertyEditor, PropertyChangeListener, ClientPropertyTableEditorComponent {
    private final int WIDTH = 250;
    private final int HEIGHT = 200;
    private String typedText;
    private JTextArea textArea;
    private JDialog dialog;

    private JOptionPane optionPane;

    private String btnSave = ClientResourceBundle.getString("form.editor.save");
    private String btnCancel = ClientResourceBundle.getString("form.editor.cancel");
    private boolean state;

    public TextPropertyEditor(Object value, ClientComponent clientComponent) {
        this(null, value, clientComponent);
    }

    public TextPropertyEditor(Component owner, Object value, ClientComponent clientComponent) {
        this(owner, value, clientComponent, null);
    }
    
    public TextPropertyEditor(Component owner, Object value, ClientComponent clientComponent, AsyncChangeInterface asyncChange) {
        textArea = new JTextArea(new PlainDocument() {
            @Override
            public void insertString(int offs, String str, AttributeSet a) throws BadLocationException {
                str = modifyInsertString(asyncChange, str, true);
                super.insertString(offs, str, a);
            }
        }, value != null ? value.toString() : "", 0, 0);
        textArea.setWrapStyleWord(true);
        textArea.setLineWrap(true);

        setViewportView(textArea);
        setPreferredSize(new Dimension(200, 200));
        dialog = new JDialog(SwingUtils.getWindow(owner), Dialog.ModalityType.DOCUMENT_MODAL);
        ClientColorUtils.designComponent(textArea, clientComponent);
        textArea.setBackground(SwingDefaults.getTableCellBackground());
        Insets insets = getTableCellMargins();
        textArea.setBorder(BorderFactory.createEmptyBorder(insets.top - 1, insets.left - 1, insets.bottom, insets.right - 1));

        String msgString1 = ClientResourceBundle.getString("form.editor.text");
        Object[] array = {msgString1, this};

        Object[] options = {btnSave, btnCancel};

        optionPane = new JOptionPane(array,
                JOptionPane.PLAIN_MESSAGE,
                JOptionPane.YES_NO_OPTION,
                null,
                options,
                options[0]);

        dialog.setContentPane(optionPane);
        dialog.setUndecorated(true);
        dialog.getRootPane().setBorder(BorderFactory.createLineBorder(Color.gray, 1));
        optionPane.addPropertyChangeListener(this);
        setFocusable(true);
        textArea.getCaret().setVisible(true);

        addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                textArea.requestFocusInWindow();
            }
        });

        textArea.setComponentPopupMenu(new EditorContextMenu(textArea));
    }

    public void clearAndHide() {
        dialog.setVisible(false);
    }

    public void setTableEditor(PropertyTableCellEditor tableEditor) {
        //пока не нужен
    }

    public Component getComponent(Point tableLocation, Rectangle cellRectangle, EventObject editEvent) {
        if (KeyStrokes.isSpaceEvent(editEvent)) {
            Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
            int x = (int) Math.min(tableLocation.getX(), screenSize.getWidth() - WIDTH);
            dialog.setBounds(x, (int) tableLocation.getY(), WIDTH, HEIGHT);
            dialog.setVisible(true);
            return null;
        } else {
            return this;
        }
    }

    public Object getCellEditorValue() {
        String text = textArea.getText();
        return text.isEmpty() ? null : text;
    }

    public boolean valueChanged() {
        return state;
    }

   @Override
    public boolean stopCellEditing() {
        return true;
    }

    @Override
    public void cancelCellEditing() { }

    public void propertyChange(PropertyChangeEvent e) {
        String prop = e.getPropertyName();

        if (isVisible() && (e.getSource() == optionPane) && (JOptionPane.VALUE_PROPERTY.equals(prop) ||
                JOptionPane.INPUT_VALUE_PROPERTY.equals(prop))) {
            Object value = optionPane.getValue();

            if (value == JOptionPane.UNINITIALIZED_VALUE) {
                //ignore reset
                return;
            }

            optionPane.setValue(JOptionPane.UNINITIALIZED_VALUE);

            if (btnSave.equals(value)) {
                state = !(textArea.getText().equals(typedText));
                typedText = textArea.getText();
                clearAndHide();
            } else {
                state = false;
                typedText = null;
                clearAndHide();
            }
        }
    }

    @Override
    public boolean requestFocusInWindow() {
        return textArea.requestFocusInWindow();
    }

    public void prepareTextEditor(boolean clear, boolean select) {
        if (clear) {
            textArea.setText("");
        } else if (select) {
            textArea.selectAll();
        }
    }
}
