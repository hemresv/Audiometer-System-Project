import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;

public class SerialCommunicator implements SerialPortDriver {
    private SerialPort serialPort;
    private TestController testController; // Gelen tepkileri iletmek için

    public void setTestController(TestController controller) {
        this.testController = controller;
    }

    public boolean connect() {
        SerialPort[] ports = SerialPort.getCommPorts();
        if (ports.length == 0) return false;

        // COM1 (sistem portu) disinda ilk portu sec
        serialPort = ports[0];
        for (SerialPort p : ports) {
            if (!p.getSystemPortName().equalsIgnoreCase("COM1")) {
                serialPort = p;
                break;
            }
        }
        serialPort.setBaudRate(9600);
        
        if (serialPort.openPort()) {
            listenForData();
            return true;
        }
        return false;
    }

    private void listenForData() {
        serialPort.addDataListener(new SerialPortDataListener() {
            @Override
            public int getListeningEvents() { return SerialPort.LISTENING_EVENT_DATA_AVAILABLE; }

            @Override
            public void serialEvent(SerialPortEvent event) {
                if (event.getEventType() != SerialPort.LISTENING_EVENT_DATA_AVAILABLE) return;
                
                byte[] newData = new byte[serialPort.bytesAvailable()];
                serialPort.readBytes(newData, newData.length);
                String response = new String(newData).trim();
                
                if (response.equals("RESPONSE") && testController != null) {
                    testController.handlePatientResponse();
                }
            }
        });
    }

    public void sendCommand(String command) {
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.writeBytes(command.getBytes(), command.length());
        }
    }

    public void disconnect() {
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
        }
    }
}