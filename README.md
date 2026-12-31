# Audiometer System

**Ankara University · Group 12 · Spring 2026**

A Java Swing desktop application for an audiometer prototype simulated in Proteus. It sends tone commands over a serial connection, tracks button responses and plots separate audiograms for the left and right ears.

[Read the project report](docs/project-report.pdf) · [Explore the decision logic](src/AudiometryCore.java) · [View the serial interface](src/SerialCommunicator.java)

![Proteus schematic of the simulated audiometer from the team report](docs/proteus.png)

The repository contains the desktop application and tests. The report documents the Arduino Uno, MCP4921 DAC and LM358 buffer. The editable Proteus project and standalone firmware are outside this repository. This is a university simulation prototype for engineering education. It has no clinical certification and should only be used with simulated inputs.

## Follow one test sequence

The operator selects an ear in the Turkish-language interface. The controller starts at 1000 Hz and 40 dB HL. The serial interface uses 9600 baud and sends a newline-terminated command in the form `FREQ:<Hz>,DPEAK:<integer>`. The receiver expects `RESPONSE`. After three seconds without a reply, the controller records a missed tone.

The prototype implements a modified Hughson–Westlake procedure. Here is one sequence from the [regression tests](src/SequenceTests.java).

| Simulated response | Next action |
| --- | --- |
| Heard at 40 | Decrease to 30 |
| Missed at 30 | Increase to 35 |
| Heard at 35 | Count the first ascending response at 35 and decrease to 25 |
| Missed at 25 and 30 | Increase twice to reach 35 again |
| Heard at 35 | Plot 35 dB HL at 1000 Hz and move to 2000 Hz |

The full frequency order is 1000, 2000, 4000, 8000, 500 and 250 Hz. The [controller](src/TestController.java) manages timers and serial events. Each response produces a new state in the decision logic. The [audiogram panel](src/AudiogramPanel.java) draws newly recorded thresholds.

## Run the tests without hardware

Use a JDK 21 installation. From the repository root, run the following commands in Windows Command Prompt. No Maven or serial device is required for these tests.

```bat
javac -encoding UTF-8 -d out src/AudiometryCore.java src/UnitTests.java src/SequenceTests.java
java -cp out UnitTests
java -cp out SequenceTests
```

The three original checks cover calibration lookup and state immutability. Three additional regression checks cover one ascending response, threshold confirmation and a full run without responses.

## Launch the desktop application

Install JDK 21 and Maven 3.9. The [Maven configuration](pom.xml) declares jSerialComm 2.11.0. The first build requires internet access.

**Before launch:** the application automatically tries to open the first available port other than COM1, falling back to the first listed port. Use an isolated setup with only the intended virtual serial port available. Without a connected simulator, the GUI cannot receive button events and timeouts can still advance the test.

```bat
mvn compile exec:java
```

The serial listener currently compares an entire read with a single response token. Split or combined messages can be missed.

## Team and responsibilities

The project brief brought together Computer Engineering, Electrical and Electronics Engineering, Biomedical Engineering and Software Engineering. The team report describes how the clinical rules, simulation, functional programming and desktop interface fit together.

| Group 12 member | Responsibility recorded in the report |
| --- | --- |
| Halit Emre Seçgin | Group lead, Java GUI development and serial communication |
| Ahmet Mete Uluç | Computer Engineering team lead and protocol logic |
| Hilal Yılmaz | Electrical and Electronics Engineering team lead and firmware |
| Furkan Ayar | Calibration and attenuation curves |
| Saltuk Buğra Acar | Signal integrity and filters |
| Fatih Mert Kara | Schematic capture and lab blocks |
| Yunus Emre Aslan | Ergonomic workflow and specifications |

The report excerpt retains the original page numbering through Appendix A. The evaluation sheet and later appendices are omitted from this edition.
