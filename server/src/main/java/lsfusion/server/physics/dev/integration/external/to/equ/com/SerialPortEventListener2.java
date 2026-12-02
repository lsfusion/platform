package lsfusion.server.physics.dev.integration.external.to.equ.com;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortEvent;

@Deprecated //deprecated since 6.3, will be removed in 8.0, use lsfusion.base.com.SerialPortEventListener2
public interface SerialPortEventListener2 {
    void serialEvent(SerialPortEvent event, SerialPort serialPort);
}