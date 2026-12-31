public interface SerialPortDriver {
    boolean connect();
    void sendCommand(String command);
    void disconnect();
    void setTestController(TestController controller);
}
