package lsfusion.client.form.design.view.flex;

import java.awt.*;

public interface FlexComponent {

    Dimension getFlexPreferredSize(Boolean vertical);
    FlexConstraints getFlexConstraints();
}
