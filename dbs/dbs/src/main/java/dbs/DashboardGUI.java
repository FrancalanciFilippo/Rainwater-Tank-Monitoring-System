package dbs;

import javax.swing.*;
import java.awt.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.json.JSONArray;
import org.json.JSONObject;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

public class DashboardGUI extends JFrame {

    private String host;
    private int port;
    private HttpClient client;

    private JLabel stateLabel;
    private JLabel valveLabel;
    private JButton modeButton;
    private JSlider valveSlider;
    private XYSeries waterLevelSeries;
    private Timer updateTimer;

    private String currentState = "NOT AVAILABLE";
    private int currentValve = 0;

    public DashboardGUI(String host, int port) {
        this.host = host;
        this.port = port;
        this.client = HttpClient.newHttpClient();

        setupGUI();
        startPeriodicUpdate();
    }

    private void setupGUI() {
        setTitle("Smart Tank Monitoring System - Dashboard");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel topPanel = createTopPanel();
        add(topPanel, BorderLayout.NORTH);

        JPanel chartPanel = createChartPanel();
        add(chartPanel, BorderLayout.CENTER);

        JPanel bottomPanel = createBottomPanel();
        add(bottomPanel, BorderLayout.SOUTH);

        setVisible(true);
        System.out.println("GUI ready");
    }

    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel statePanel = new JPanel(new BorderLayout());
        statePanel.setBorder(BorderFactory.createTitledBorder("System State"));
        stateLabel = new JLabel("NOT AVAILABLE", SwingConstants.CENTER);
        statePanel.add(stateLabel, BorderLayout.CENTER);
        panel.add(statePanel);

        JPanel valvePanel = new JPanel(new BorderLayout());
        valvePanel.setBorder(BorderFactory.createTitledBorder("Valve Opening"));
        valveLabel = new JLabel("0%", SwingConstants.CENTER);
        valvePanel.add(valveLabel, BorderLayout.CENTER);
        panel.add(valvePanel);

        JPanel buttonPanel = new JPanel(new BorderLayout());
        buttonPanel.setBorder(BorderFactory.createTitledBorder("Mode Control"));
        modeButton = new JButton("Switch to MANUAL");
        modeButton.addActionListener(e -> toggleMode());
        buttonPanel.add(modeButton, BorderLayout.CENTER);
        panel.add(buttonPanel);

        return panel;
    }

    private JPanel createChartPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Water Level History"));

        waterLevelSeries = new XYSeries("Water Level");
        XYSeriesCollection dataset = new XYSeriesCollection(waterLevelSeries);

        JFreeChart chart = ChartFactory.createXYLineChart(
                "Rainwater Level Over Time",
                "Time (seconds ago)",
                "Water Level (cm)",
                dataset,
                PlotOrientation.VERTICAL,
                true,
                true,
                false);

        ChartPanel chartPanel = new ChartPanel(chart);
        panel.add(chartPanel, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel label = new JLabel("Valve Opening (%):", SwingConstants.CENTER);
        panel.add(label, BorderLayout.WEST);

        valveSlider = new JSlider(0, 100, 0);
        valveSlider.setMajorTickSpacing(25);
        valveSlider.setMinorTickSpacing(5);
        valveSlider.setPaintTicks(true);
        valveSlider.setPaintLabels(true);
        valveSlider.addChangeListener(e -> {
            if (!valveSlider.getValueIsAdjusting() && currentState.equals("MANUAL")) {
                sendValveCommand(valveSlider.getValue());
            }
        });
        panel.add(valveSlider, BorderLayout.CENTER);

        return panel;
    }

    private void startPeriodicUpdate() {
        updateTimer = new Timer(1000, e -> fetchDataFromCUS());
        updateTimer.start();
        fetchDataFromCUS();
    }

    private void fetchDataFromCUS() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + host + ":" + port + "/api/data"))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JSONObject data = new JSONObject(response.body());
                updateGUI(data);
            } else {
                setNotAvailable();
            }
        } catch (Exception e) {
            setNotAvailable();
        }
    }

    private void updateGUI(JSONObject data) {
        currentState = data.getString("state");
        stateLabel.setText(currentState);

        currentValve = data.getInt("valvePercent");
        valveLabel.setText(currentValve + "%");
        valveSlider.setValue(currentValve);

        if (currentState.equals("AUTOMATIC")) {
            modeButton.setText("Switch to MANUAL");
            modeButton.setEnabled(true);
            valveSlider.setEnabled(false);
        } else if (currentState.equals("MANUAL")) {
            modeButton.setText("Switch to AUTOMATIC");
            modeButton.setEnabled(true);
            valveSlider.setEnabled(true);
        } else {
            modeButton.setEnabled(false);
            valveSlider.setEnabled(false);
        }

        JSONArray history = data.getJSONArray("waterLevelHistory");
        waterLevelSeries.clear();

        long now = System.currentTimeMillis();
        for (int i = 0; i < history.length(); i++) {
            JSONObject point = history.getJSONObject(i);
            long time = point.getLong("time");
            double level = point.getDouble("level");
            double secondsAgo = (now - time) / 1000.0;
            waterLevelSeries.add(-secondsAgo, level);
        }
    }

    private void setNotAvailable() {
        currentState = "NOT AVAILABLE";
        stateLabel.setText("NOT AVAILABLE");
        valveLabel.setText("--");
        modeButton.setEnabled(false);
        valveSlider.setEnabled(false);
    }

    private void toggleMode() {
        String newMode = currentState.equals("AUTOMATIC") ? "MANUAL" : "AUTOMATIC";

        try {
            JSONObject body = new JSONObject();
            body.put("mode", newMode);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + host + ":" + port + "/api/mode"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();

            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                System.out.println("Mode changed to " + newMode);
                fetchDataFromCUS();
            }
        } catch (Exception e) {
            System.out.println("Error changing mode: " + e.getMessage());
        }
    }

    private void sendValveCommand(int percent) {
        try {
            JSONObject body = new JSONObject();
            body.put("percent", percent);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + host + ":" + port + "/api/valve"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();

            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                System.out.println("Valve set to " + percent + "%");
            }
        } catch (Exception e) {
            System.out.println("Error setting valve: " + e.getMessage());
        }
    }
}
