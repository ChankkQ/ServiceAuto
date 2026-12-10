package md.ulim.serviceauto;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.Locale;

import md.ulim.serviceauto.data.DatabaseHelper;
import md.ulim.serviceauto.model.RepairOrder;
import md.ulim.serviceauto.model.ServiceCatalog;

/**
 * ACTIVITY 3 – detaliile comenzii.
 * Primește prin Intent id-ul comenzii, numele clientului, automobilul și numărul,
 * le afișează, apoi citește restul informației din baza de date.
 * Permite modificarea, schimbarea statusului, ștergerea și apelarea clientului.
 */
public class OrderDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_ORDER_ID = "md.ulim.serviceauto.DETAILS_ORDER_ID";
    public static final String EXTRA_CLIENT_NAME = "md.ulim.serviceauto.CLIENT_NAME";
    public static final String EXTRA_CAR_TITLE = "md.ulim.serviceauto.CAR_TITLE";
    public static final String EXTRA_PLATE_NUMBER = "md.ulim.serviceauto.PLATE_NUMBER";

    private DatabaseHelper dbHelper;
    private long orderId;
    private RepairOrder order;

    private ImageView carImageView;
    private TextView headerClientTextView;
    private TextView headerCarTextView;
    private TextView statusTextView;
    private TextView phoneTextView;
    private TextView carInfoTextView;
    private TextView receiveDateTextView;
    private TextView servicesTextView;
    private TextView descriptionTextView;
    private TextView costDetailsTextView;
    private TextView totalCostTextView;

    /** Deschide ecranul de modificare și primește rezultatul lui. */
    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    this::onEditResult);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_details);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new DatabaseHelper(this);
        findViews();

        // ---- Recepționarea datelor transmise prin Intent ----
        Intent intent = getIntent();
        orderId = intent.getLongExtra(EXTRA_ORDER_ID, -1);
        String clientName = intent.getStringExtra(EXTRA_CLIENT_NAME);
        String carTitle = intent.getStringExtra(EXTRA_CAR_TITLE);
        String plateNumber = intent.getStringExtra(EXTRA_PLATE_NUMBER);

        // Afișăm imediat datele primite
        setTitle("Comanda nr. " + orderId);
        headerClientTextView.setText(clientName);
        headerCarTextView.setText(carTitle + " • " + plateNumber);

        Button callButton = findViewById(R.id.callButton);
        Button changeStatusButton = findViewById(R.id.changeStatusButton);
        Button editButton = findViewById(R.id.editButton);
        Button deleteButton = findViewById(R.id.deleteButton);

        callButton.setOnClickListener(v -> callClient());
        changeStatusButton.setOnClickListener(v -> showChangeStatusDialog());
        editButton.setOnClickListener(v -> openEditOrder());
        deleteButton.setOnClickListener(v -> confirmDelete());

        loadOrder();
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        carImageView = findViewById(R.id.carImageView);
        headerClientTextView = findViewById(R.id.headerClientTextView);
        headerCarTextView = findViewById(R.id.headerCarTextView);
        statusTextView = findViewById(R.id.statusTextView);
        phoneTextView = findViewById(R.id.phoneTextView);
        carInfoTextView = findViewById(R.id.carInfoTextView);
        receiveDateTextView = findViewById(R.id.receiveDateTextView);
        servicesTextView = findViewById(R.id.servicesTextView);
        descriptionTextView = findViewById(R.id.descriptionTextView);
        costDetailsTextView = findViewById(R.id.costDetailsTextView);
        totalCostTextView = findViewById(R.id.totalCostTextView);
    }

    /** Citește comanda din baza de date după id și o afișează. */
    private void loadOrder() {
        order = dbHelper.getOrderById(orderId);
        if (order == null) {
            Toast.makeText(this, "Comanda nu a fost găsită", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        showOrder();
    }

    private void showOrder() {
        headerClientTextView.setText(order.getClientName());
        headerCarTextView.setText(order.getCarTitle() + " • " + order.getPlateNumber());

        // Culoarea imaginii și a etichetei depinde de status
        int statusColor = ContextCompat.getColor(this,
                ServiceCatalog.getStatusColorRes(order.getStatus()));
        carImageView.setColorFilter(statusColor);
        statusTextView.setText(order.getStatus());
        GradientDrawable badge = (GradientDrawable) statusTextView.getBackground().mutate();
        badge.setColor(statusColor);

        phoneTextView.setText(order.getClientPhone());
        carInfoTextView.setText(String.format(Locale.getDefault(),
                "An: %d • %s • %,d km", order.getCarYear(), order.getFuelType(), order.getMileage()));
        receiveDateTextView.setText(order.getReceiveDate());

        // Lista serviciilor cu prețuri
        StringBuilder servicesText = new StringBuilder();
        List<String> services = order.getServicesList();
        for (String service : services) {
            if (servicesText.length() > 0) {
                servicesText.append('\n');
            }
            servicesText.append("• ").append(service).append(" — ")
                    .append(ServiceCatalog.formatMoney(ServiceCatalog.getServicePrice(service)));
        }
        servicesTextView.setText(servicesText.length() > 0 ? servicesText.toString() : "—");

        String description = order.getDescription();
        descriptionTextView.setText(description == null || description.isEmpty() ? "—" : description);

        StringBuilder costText = new StringBuilder();
        costText.append("Servicii: ")
                .append(ServiceCatalog.formatMoney(ServiceCatalog.calculateServicesSum(services)))
                .append("\nPiese: ").append(ServiceCatalog.formatMoney(order.getPartsCost()))
                .append("\nUrgentă: ").append(order.isUrgent() ? "da (+20%)" : "nu")
                .append("\nReducere: ").append(order.getDiscountPercent()).append("%");
        costDetailsTextView.setText(costText.toString());
        totalCostTextView.setText("Total: " + ServiceCatalog.formatMoney(order.getTotalCost()));
    }

    // =====================================================================
    //  Acțiuni
    // =====================================================================

    /** Deschide aplicația „Telefon” cu numărul clientului (fără apel automat). */
    private void callClient() {
        Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + order.getClientPhone()));
        try {
            startActivity(dialIntent);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "Nu există aplicație pentru apeluri", Toast.LENGTH_SHORT).show();
        }
    }

    private void openEditOrder() {
        Intent intent = new Intent(this, OrderEditActivity.class);
        intent.putExtra(OrderEditActivity.EXTRA_ORDER_ID, order.getId());
        editLauncher.launch(intent);
    }

    /** Rezultatul returnat de OrderEditActivity. */
    private void onEditResult(ActivityResult result) {
        if (result.getResultCode() == RESULT_OK) {
            loadOrder();
            String message = result.getData() != null
                    ? result.getData().getStringExtra(OrderEditActivity.EXTRA_RESULT_MESSAGE)
                    : null;
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            }
            // Transmitem mai departe ecranului principal că datele s-au schimbat
            returnResult("Comanda a fost actualizată");
        }
    }

    /** AlertDialog cu alegerea unui status nou. */
    private void showChangeStatusDialog() {
        int checkedIndex = ServiceCatalog.indexOfStatus(order.getStatus());
        new AlertDialog.Builder(this)
                .setTitle("Statusul comenzii")
                .setSingleChoiceItems(ServiceCatalog.STATUSES, checkedIndex, (dialog, which) -> {
                    String newStatus = ServiceCatalog.STATUSES[which];
                    dbHelper.updateStatus(order.getId(), newStatus);
                    dialog.dismiss();
                    loadOrder();
                    Toast.makeText(this, "Status nou: " + newStatus, Toast.LENGTH_SHORT).show();
                    returnResult("Statusul a fost schimbat: " + newStatus);
                })
                .setNegativeButton("Anulează", null)
                .show();
    }

    /** Ștergerea comenzii cu confirmare. */
    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Ștergerea comenzii")
                .setMessage("Sigur doriți să ștergeți comanda clientului "
                        + order.getClientName() + "?\nAceastă acțiune nu poate fi anulată.")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("Șterge", (dialog, which) -> {
                    dbHelper.deleteOrder(order.getId());
                    returnResult("Comanda a fost ștearsă");
                    finish();
                })
                .setNegativeButton("Anulează", null)
                .show();
    }

    /** Pregătește rezultatul (RESULT_OK + mesaj) pentru ecranul principal. */
    private void returnResult(String message) {
        Intent resultIntent = new Intent();
        resultIntent.putExtra(OrderEditActivity.EXTRA_RESULT_MESSAGE, message);
        setResult(RESULT_OK, resultIntent);
    }
}
