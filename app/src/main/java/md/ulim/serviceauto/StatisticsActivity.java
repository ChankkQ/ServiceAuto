package md.ulim.serviceauto;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import md.ulim.serviceauto.data.DatabaseHelper;
import md.ulim.serviceauto.model.RepairOrder;
import md.ulim.serviceauto.model.ServiceCatalog;

/**
 * ACTIVITY 4 – statistica service-ului.
 * Calculează indicatorii specifici domeniului: numărul comenzilor pe statusuri,
 * venitul din comenzile finalizate, costul mediu, cel mai solicitat serviciu etc.
 */
public class StatisticsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);
        setTitle(R.string.title_statistics);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Button backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> finish());

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        List<RepairOrder> orders = dbHelper.getAllOrders();
        dbHelper.close();

        showStatistics(orders);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showStatistics(List<RepairOrder> orders) {
        int total = orders.size();
        int received = 0;
        int inProgress = 0;
        int done = 0;
        int urgentCount = 0;
        double totalValue = 0;
        double doneRevenue = 0;
        double unpaidValue = 0;
        RepairOrder mostExpensive = null;

        Map<String, Integer> serviceCounter = new HashMap<>();
        Map<String, Integer> brandCounter = new HashMap<>();

        for (RepairOrder order : orders) {
            String status = order.getStatus();
            if (ServiceCatalog.STATUS_DONE.equals(status)) {
                done++;
                doneRevenue += order.getTotalCost();
            } else {
                unpaidValue += order.getTotalCost();
                if (ServiceCatalog.STATUS_IN_PROGRESS.equals(status)) {
                    inProgress++;
                } else {
                    received++;
                }
            }
            if (order.isUrgent()) {
                urgentCount++;
            }
            totalValue += order.getTotalCost();
            if (mostExpensive == null || order.getTotalCost() > mostExpensive.getTotalCost()) {
                mostExpensive = order;
            }
            for (String service : order.getServicesList()) {
                increment(serviceCounter, service);
            }
            increment(brandCounter, order.getCarBrand());
        }

        double average = total == 0 ? 0 : totalValue / total;

        // ---- Comenzi pe statusuri ----
        ((TextView) findViewById(R.id.totalOrdersTextView))
                .setText("Total comenzi: " + total);
        showStatusRow(R.id.receivedTextView, R.id.receivedProgressBar,
                ServiceCatalog.STATUS_RECEIVED, received, total);
        showStatusRow(R.id.inProgressTextView, R.id.inProgressProgressBar,
                ServiceCatalog.STATUS_IN_PROGRESS, inProgress, total);
        showStatusRow(R.id.doneTextView, R.id.doneProgressBar,
                ServiceCatalog.STATUS_DONE, done, total);

        // ---- Indicatori financiari ----
        String finance = "Valoarea tuturor comenzilor: " + ServiceCatalog.formatMoney(totalValue)
                + "\nVenit din comenzile finalizate: " + ServiceCatalog.formatMoney(doneRevenue)
                + "\nÎn așteptare (nefinalizate): " + ServiceCatalog.formatMoney(unpaidValue)
                + "\nCostul mediu al unei comenzi: " + ServiceCatalog.formatMoney(average)
                + "\nComenzi urgente: " + urgentCount;
        ((TextView) findViewById(R.id.financeTextView)).setText(finance);

        // ---- Cele mai solicitate ----
        String popular;
        if (total == 0) {
            popular = "Nu există comenzi.";
        } else {
            String topService = findMostFrequent(serviceCounter);
            String topBrand = findMostFrequent(brandCounter);
            popular = "Cel mai solicitat serviciu: " + topService
                    + " (" + serviceCounter.getOrDefault(topService, 0) + " ori)"
                    + "\nCea mai frecventă marcă: " + topBrand
                    + " (" + brandCounter.getOrDefault(topBrand, 0) + ")"
                    + "\nCea mai scumpă comandă: " + mostExpensive.getClientName()
                    + ", " + mostExpensive.getCarTitle()
                    + " – " + ServiceCatalog.formatMoney(mostExpensive.getTotalCost());
        }
        ((TextView) findViewById(R.id.popularTextView)).setText(popular);
    }

    private void showStatusRow(int textViewId, int progressBarId, String status, int count, int total) {
        int percent = total == 0 ? 0 : count * 100 / total;
        ((TextView) findViewById(textViewId)).setText(String.format(Locale.getDefault(),
                "%s: %d (%d%%)", status, count, percent));
        ProgressBar progressBar = findViewById(progressBarId);
        progressBar.setMax(100);
        progressBar.setProgress(percent);
    }

    private static void increment(Map<String, Integer> counter, String key) {
        Integer current = counter.get(key);
        counter.put(key, current == null ? 1 : current + 1);
    }

    private static String findMostFrequent(Map<String, Integer> counter) {
        String bestKey = "—";
        int bestCount = 0;
        for (Map.Entry<String, Integer> entry : counter.entrySet()) {
            if (entry.getValue() > bestCount) {
                bestKey = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return bestKey;
    }
}
