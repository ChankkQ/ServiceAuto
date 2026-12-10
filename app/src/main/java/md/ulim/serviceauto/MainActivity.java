package md.ulim.serviceauto;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import md.ulim.serviceauto.adapter.OrderAdapter;
import md.ulim.serviceauto.data.DatabaseHelper;
import md.ulim.serviceauto.model.RepairOrder;
import md.ulim.serviceauto.model.ServiceCatalog;

/**
 * ACTIVITY 1 – ecranul principal.
 * Afișează lista comenzilor, permite căutarea, filtrarea după status, sortarea,
 * trecerea la celelalte ecrane și ștergerea comenzilor prin meniul contextual.
 */
public class MainActivity extends AppCompatActivity {

    private static final String FILTER_ALL = "Toate";

    private static final int SORT_BY_DATE = 0;
    private static final int SORT_BY_COST = 1;
    private static final int SORT_BY_CLIENT = 2;
    private static final String[] SORT_OPTIONS = {
            "După data primirii (cele mai noi)",
            "După cost (descrescător)",
            "După numele clientului (A–Z)"
    };

    private DatabaseHelper dbHelper;

    /** Toate comenzile citite din baza de date. */
    private final List<RepairOrder> allOrders = new ArrayList<>();
    /** Comenzile afișate după căutare și filtrare. */
    private final List<RepairOrder> shownOrders = new ArrayList<>();

    private OrderAdapter orderAdapter;
    private EditText searchEditText;
    private Spinner statusFilterSpinner;
    private TextView summaryTextView;
    private TextView progressTextView;
    private ProgressBar completedProgressBar;

    private int sortMode = SORT_BY_DATE;

    /**
     * Lansator pentru Activity-urile care returnează un rezultat
     * (adăugare, modificare, detalii). Rezultatul conține un mesaj text.
     */
    private final ActivityResultLauncher<Intent> orderActivityLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    this::onOrderActivityResult);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        searchEditText = findViewById(R.id.searchEditText);
        statusFilterSpinner = findViewById(R.id.statusFilterSpinner);
        summaryTextView = findViewById(R.id.summaryTextView);
        progressTextView = findViewById(R.id.progressTextView);
        completedProgressBar = findViewById(R.id.completedProgressBar);
        ListView ordersListView = findViewById(R.id.ordersListView);
        Button addOrderButton = findViewById(R.id.addOrderButton);

        // Lista: adaptorul primește colecția de obiecte shownOrders
        orderAdapter = new OrderAdapter(this, shownOrders);
        ordersListView.setAdapter(orderAdapter);
        ordersListView.setEmptyView(findViewById(R.id.emptyTextView));

        // Apăsare scurtă pe element – deschidem detaliile comenzii
        ordersListView.setOnItemClickListener((parent, view, position, id) ->
                openOrderDetails(shownOrders.get(position)));

        // Apăsare lungă – meniul contextual
        registerForContextMenu(ordersListView);

        setupStatusFilter();
        setupSearch();

        addOrderButton.setOnClickListener(v -> openAddOrder());
    }

    /** La revenirea pe ecran reîncărcăm datele din baza de date. */
    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    // =====================================================================
    //  Configurarea elementelor de control
    // =====================================================================

    private void setupStatusFilter() {
        List<String> filterOptions = new ArrayList<>();
        filterOptions.add(FILTER_ALL);
        Collections.addAll(filterOptions, ServiceCatalog.STATUSES);

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, filterOptions);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusFilterSpinner.setAdapter(spinnerAdapter);

        statusFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilterAndSort();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // nimic
            }
        });
    }

    private void setupSearch() {
        // Lista se filtrează imediat ce utilizatorul tastează
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilterAndSort();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // =====================================================================
    //  Încărcarea, filtrarea și sortarea datelor
    // =====================================================================

    private void loadOrders() {
        allOrders.clear();
        allOrders.addAll(dbHelper.getAllOrders());
        updateCompletedProgress();
        applyFilterAndSort();
    }

    /** Căutare + filtrare după status + sortare, apoi actualizarea listei. */
    private void applyFilterAndSort() {
        String query = searchEditText.getText().toString().trim().toLowerCase(Locale.getDefault());
        Object selected = statusFilterSpinner.getSelectedItem();
        String statusFilter = selected == null ? FILTER_ALL : selected.toString();

        shownOrders.clear();
        for (RepairOrder order : allOrders) {
            boolean statusMatches = FILTER_ALL.equals(statusFilter)
                    || statusFilter.equals(order.getStatus());
            boolean textMatches = query.isEmpty()
                    || order.getClientName().toLowerCase(Locale.getDefault()).contains(query)
                    || order.getCarTitle().toLowerCase(Locale.getDefault()).contains(query)
                    || order.getPlateNumber().toLowerCase(Locale.getDefault()).contains(query);
            if (statusMatches && textMatches) {
                shownOrders.add(order);
            }
        }

        sortOrders(shownOrders);
        orderAdapter.notifyDataSetChanged();
        updateSummary();
    }

    private void sortOrders(List<RepairOrder> orders) {
        if (sortMode == SORT_BY_COST) {
            orders.sort((a, b) -> Double.compare(b.getTotalCost(), a.getTotalCost()));
        } else if (sortMode == SORT_BY_CLIENT) {
            orders.sort((a, b) -> a.getClientName().compareToIgnoreCase(b.getClientName()));
        } else {
            orders.sort(new Comparator<RepairOrder>() {
                @Override
                public int compare(RepairOrder a, RepairOrder b) {
                    Date dateA = ServiceCatalog.parseDate(a.getReceiveDate());
                    Date dateB = ServiceCatalog.parseDate(b.getReceiveDate());
                    if (dateA == null || dateB == null) {
                        return Long.compare(b.getId(), a.getId());
                    }
                    return dateB.compareTo(dateA);
                }
            });
        }
    }

    /** Calculează numărul și valoarea totală a comenzilor afișate. */
    private void updateSummary() {
        double totalValue = 0;
        for (RepairOrder order : shownOrders) {
            totalValue += order.getTotalCost();
        }
        summaryTextView.setText(String.format(Locale.getDefault(),
                "Afișate: %d comenzi • Valoare: %s",
                shownOrders.size(), ServiceCatalog.formatMoney(totalValue)));
    }

    /** ProgressBar: ce parte din toate comenzile este finalizată. */
    private void updateCompletedProgress() {
        int doneCount = 0;
        for (RepairOrder order : allOrders) {
            if (ServiceCatalog.STATUS_DONE.equals(order.getStatus())) {
                doneCount++;
            }
        }
        int percent = allOrders.isEmpty() ? 0 : doneCount * 100 / allOrders.size();
        completedProgressBar.setProgress(percent);
        progressTextView.setText(String.format(Locale.getDefault(),
                "Comenzi finalizate: %d din %d (%d%%)", doneCount, allOrders.size(), percent));
    }

    // =====================================================================
    //  Trecerea între Activity
    // =====================================================================

    private void openAddOrder() {
        Intent intent = new Intent(this, OrderEditActivity.class);
        orderActivityLauncher.launch(intent);
    }

    private void openEditOrder(RepairOrder order) {
        Intent intent = new Intent(this, OrderEditActivity.class);
        intent.putExtra(OrderEditActivity.EXTRA_ORDER_ID, order.getId());
        orderActivityLauncher.launch(intent);
    }

    /** Transmiterea datelor prin Intent și putExtra() către ecranul de detalii. */
    private void openOrderDetails(RepairOrder order) {
        Intent intent = new Intent(this, OrderDetailsActivity.class);
        intent.putExtra(OrderDetailsActivity.EXTRA_ORDER_ID, order.getId());
        intent.putExtra(OrderDetailsActivity.EXTRA_CLIENT_NAME, order.getClientName());
        intent.putExtra(OrderDetailsActivity.EXTRA_CAR_TITLE, order.getCarTitle());
        intent.putExtra(OrderDetailsActivity.EXTRA_PLATE_NUMBER, order.getPlateNumber());
        orderActivityLauncher.launch(intent);
    }

    /** Prelucrarea rezultatului returnat de alt Activity. */
    private void onOrderActivityResult(ActivityResult result) {
        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
            String message = result.getData().getStringExtra(OrderEditActivity.EXTRA_RESULT_MESSAGE);
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            }
        }
        // Lista se reîncarcă automat în onResume()
    }

    // =====================================================================
    //  Meniul aplicației (Options Menu)
    // =====================================================================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_add) {
            openAddOrder();
            return true;
        } else if (itemId == R.id.action_sort) {
            showSortDialog();
            return true;
        } else if (itemId == R.id.action_statistics) {
            startActivity(new Intent(this, StatisticsActivity.class));
            return true;
        } else if (itemId == R.id.action_about) {
            showAboutDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // =====================================================================
    //  Meniul contextual (apăsare lungă pe element)
    // =====================================================================

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        getMenuInflater().inflate(R.menu.menu_order_context, menu);
        AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        RepairOrder order = shownOrders.get(info.position);
        menu.setHeaderTitle(order.getClientName() + " – " + order.getCarTitle());
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info =
                (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        if (info == null) {
            return super.onContextItemSelected(item);
        }
        RepairOrder order = shownOrders.get(info.position);
        int itemId = item.getItemId();

        if (itemId == R.id.context_view) {
            openOrderDetails(order);
            return true;
        } else if (itemId == R.id.context_edit) {
            openEditOrder(order);
            return true;
        } else if (itemId == R.id.context_status) {
            showChangeStatusDialog(order);
            return true;
        } else if (itemId == R.id.context_delete) {
            confirmDeleteOrder(order);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    // =====================================================================
    //  Ferestre de dialog (AlertDialog)
    // =====================================================================

    /** Dialog cu o listă de opțiuni: alegerea modului de sortare. */
    private void showSortDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Sortarea comenzilor")
                .setSingleChoiceItems(SORT_OPTIONS, sortMode, (dialog, which) -> {
                    sortMode = which;
                    applyFilterAndSort();
                    dialog.dismiss();
                    Toast.makeText(this, "Sortare: " + SORT_OPTIONS[which],
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Anulează", null)
                .show();
    }

    /** Dialog pentru schimbarea statusului comenzii. */
    private void showChangeStatusDialog(RepairOrder order) {
        int checkedIndex = ServiceCatalog.indexOfStatus(order.getStatus());
        new AlertDialog.Builder(this)
                .setTitle("Statusul comenzii")
                .setSingleChoiceItems(ServiceCatalog.STATUSES, checkedIndex, (dialog, which) -> {
                    String newStatus = ServiceCatalog.STATUSES[which];
                    dbHelper.updateStatus(order.getId(), newStatus);
                    dialog.dismiss();
                    Toast.makeText(this, "Status nou: " + newStatus, Toast.LENGTH_SHORT).show();
                    loadOrders();
                })
                .setNegativeButton("Anulează", null)
                .show();
    }

    /** Ștergerea comenzii cu confirmare. */
    private void confirmDeleteOrder(RepairOrder order) {
        new AlertDialog.Builder(this)
                .setTitle("Ștergerea comenzii")
                .setMessage("Sigur doriți să ștergeți comanda clientului "
                        + order.getClientName() + " (" + order.getCarTitle() + ")?")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("Șterge", (dialog, which) -> {
                    dbHelper.deleteOrder(order.getId());
                    Toast.makeText(this, "Comanda a fost ștearsă", Toast.LENGTH_SHORT).show();
                    loadOrders();
                })
                .setNegativeButton("Anulează", null)
                .show();
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Despre aplicație")
                .setMessage("Service Auto v1.0\n\n"
                        + "Evidența clienților, automobilelor și lucrărilor de reparație.\n\n"
                        + "• Apăsare scurtă pe comandă – detalii\n"
                        + "• Apăsare lungă – editare, status, ștergere\n"
                        + "• Datele se păstrează în baza de date SQLite.")
                .setPositiveButton("OK", null)
                .show();
    }
}
