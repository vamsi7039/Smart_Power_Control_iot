
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.Date;
import java.util.Random;
import org.cloudbus.cloudsim.Log;
import org.cloudbus.cloudsim.core.CloudSim;

public class SmartPowerControl {

    private static final double POWER_LIMIT = 300; // Threshold
    private static final int INTERVAL_MS = 20000;   // Interval (e.g., every 20 seconds)

    public static void main(String[] args) {
        Log.printLine("🚀 Starting Smart Power Control System (Continuous Monitoring)...");

        try {
            // Initialize CloudSim
            CloudSim.init(1, Calendar.getInstance(), false);

            // Create Appliances
            SmartAppliance fridge = new SmartAppliance("Fridge", 150);
            SmartAppliance light = new SmartAppliance("Light", 50);
            SmartAppliance fan = new SmartAppliance("Fan", 75);
            SmartAppliance[] appliances = {fridge, light, fan};

            // Create Smart Meter
            SmartMeter meter = new SmartMeter();

            // Infinite Loop for Real-Time Monitoring
            while (true) {
                // Optional: Simulate fluctuations in power consumption
                simulateFluctuation(appliances);

                // Measure Power Usage
                meter.reset();
                meter.measurePowerUsage(appliances);

                // Display Power Info
                meter.displayPowerDetails();
                meter.displayTotalPowerUsage();

                // Alert if usage exceeds threshold
                if (meter.getTotalPowerUsage() > POWER_LIMIT) {
                    Log.printLine("⚠️ Alert: Power usage exceeds " + POWER_LIMIT + " W!");
                }

                // Send to Firebase
                sendDataToFirebase(meter, appliances);

                // Sleep before next cycle
                Thread.sleep(INTERVAL_MS);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Send data to Firebase
    private static void sendDataToFirebase(SmartMeter meter, SmartAppliance[] appliances) {
        try {
            String firebaseURL = "https://smartpowercontrol-7341b-default-rtdb.firebaseio.com/power_logs.json";
            String timestamp = new Date().toString();

            StringBuilder jsonBuilder = new StringBuilder();
            jsonBuilder.append("{");
            jsonBuilder.append("\"timestamp\": \"").append(timestamp).append("\",");
            jsonBuilder.append("\"totalPowerUsage\": ").append(meter.getTotalPowerUsage()).append(",");
            jsonBuilder.append("\"totalVoltage\": ").append(meter.getTotalVoltage()).append(",");
            jsonBuilder.append("\"totalCurrent\": ").append(meter.getTotalCurrent()).append(",");
            jsonBuilder.append("\"devices\": {");

            for (int i = 0; i < appliances.length; i++) {
                SmartAppliance device = appliances[i];
                double power = device.getPowerConsumption();
                double current = power / meter.getTotalVoltage();

                jsonBuilder.append("\"").append(device.getName()).append("\": {");
                jsonBuilder.append("\"power\": ").append(power).append(",");
                jsonBuilder.append("\"current\": ").append(String.format("%.2f", current));
                jsonBuilder.append("}");

                if (i < appliances.length - 1) {
                    jsonBuilder.append(",");
                }
            }

            jsonBuilder.append("}");
            jsonBuilder.append("}");

            String jsonData = jsonBuilder.toString();

            URL url = new URL(firebaseURL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; utf-8");
            conn.setDoOutput(true);

            OutputStream os = conn.getOutputStream();
            os.write(jsonData.getBytes("utf-8"));
            os.flush();
            os.close();

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                Log.printLine("✅ Data sent to Firebase.");
            } else {
                Log.printLine("❌ Failed to send data. Code: " + responseCode);
            }

            conn.disconnect();

        } catch (Exception e) {
            Log.printLine("❌ Firebase Error: " + e.getMessage());
        }
    }

    // Simulate random fluctuation
    private static void simulateFluctuation(SmartAppliance[] appliances) {
        Random rand = new Random();
        for (SmartAppliance appliance : appliances) {
            double original = appliance.getPowerConsumption();
            double variation = (rand.nextDouble() * 0.2 - 0.1) * original; // ±10%
            double newPower = original + variation;
            appliance.setPowerConsumption(Math.max(0, newPower)); // Avoid negative power
        }
    }

    // Smart Appliance Class
    static class SmartAppliance {

        private String name;
        private double powerConsumption;

        public SmartAppliance(String name, double powerConsumption) {
            this.name = name;
            this.powerConsumption = powerConsumption;
        }

        public String getName() {
            return name;
        }

        public double getPowerConsumption() {
            return powerConsumption;
        }

        public void setPowerConsumption(double powerConsumption) {
            this.powerConsumption = powerConsumption;
        }
    }

    // Smart Meter Class
    static class SmartMeter {

        private double totalPowerUsage = 0;
        private final double totalVoltage = 230;
        private double totalCurrent = 0;

        public void measurePowerUsage(SmartAppliance[] appliances) {
            for (SmartAppliance appliance : appliances) {
                double power = appliance.getPowerConsumption();
                double current = power / totalVoltage;
                totalPowerUsage += power;
                totalCurrent += current;
                Log.printLine(appliance.getName() + " -> Power: " + String.format("%.2f", power) + " W, Current: " + String.format("%.2f", current) + " A");
            }
        }

        public void displayPowerDetails() {
            Log.printLine("🔌 Total Voltage: " + totalVoltage + " V");
            Log.printLine("🔌 Total Current: " + String.format("%.2f", totalCurrent) + " A");
        }

        public void displayTotalPowerUsage() {
            Log.printLine("🔋 Total Power Consumption: " + String.format("%.2f", totalPowerUsage) + " W");
        }

        public double getTotalPowerUsage() {
            return totalPowerUsage;
        }

        public double getTotalVoltage() {
            return totalVoltage;
        }

        public double getTotalCurrent() {
            return totalCurrent;
        }

        public void reset() {
            totalPowerUsage = 0;
            totalCurrent = 0;
        }
    }
}
