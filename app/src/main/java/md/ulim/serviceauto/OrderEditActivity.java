package md.ulim.serviceauto;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import md.ulim.serviceauto.data.DatabaseHelper;
import md.ulim.serviceauto.model.RepairOrder;
import md.ulim.serviceauto.model.ServiceCatalog;

/**
 * ACTIVITY 2 – adăugarea unei comenzi noi sau modificarea uneia existente.
 * Dacă în Intent este transmis EXTRA_ORDER_ID, ecranul lucrează în modul „modificare”.
 * La salvare returnează rezultatul (RESULT_OK + mesaj) Activity-ului care l-a deschis.
 */
public class OrderEditActivity extends AppCompatActivity {

    public static final String EXTRA_ORDER_ID = "md.ulim.serviceauto.EDIT_ORDER_ID";
    public static final String EXTRA_RESULT_MESSAGE = "md.ulim.serviceauto.RESULT_MESSAGE";

    private static final int MIN_CAR_YEAR = 1960;
    private static final int MAX_MILEAGE = 2_000_000;
    private static final double MAX_PARTS_COST = 1_000_000;

    private DatabaseHelper dbHelper;
    /** Comanda care se modifică; null – dacă se adaugă o comandă nouă. */
    private RepairOrder editedOrder;

    private EditText clientNameEditText;
    private EditText clientPhoneEditText;
    private Spinner carBrandSpinner;
    private EditText carModelEditText;
    private EditText plateNumberEditText;
    private EditText carYearEditText;
    private EditText mileageEditText;
    private RadioGroup fuelRadioGroup;
    private TextView receiveDateTextView;
    private EditText partsCostEditText;
    private EditText descriptionEditText;
    private SwitchCompat urgentSwitch;
    private SeekBar discountSeekBar;
    private TextView discountTextView;
    private TextView costDetailsTextView;
    private TextView totalCostTextView;

    private final List<CheckBox> serviceCheckBoxes = new ArrayList<>();
    /** Data primirii selectată în DatePickerDialog. */
    private final Calendar receiveDate = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_edit);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new DatabaseHelper(this);
        findViews();
        setupBrandSpinner();
        createServiceCheckBoxes();
        setupListeners();

        // Verificăm dacă am primit id-ul unei comenzi pentru modificare
        long orderId = getIntent().getLongExtra(EXTRA_ORDER_ID, -1);
        if (orderId != -1) {
            editedOrder = dbHelper.getOrderById(orderId);
        }

        if (editedOrder != null) {
            setTitle(R.string.title_edit_order);
            fillForm(editedOrder);
        } else {
            setTitle(R.string.title_add_order);
            fuelRadioGroup.check(R.id.fuelPetrolRadioButton);
        }

        updateDateText();
        updateDiscountText();
        updateTotalCost();
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    /** Butonul „înapoi” din bara de sus. */
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // =====================================================================
    //  Inițializarea elementelor
    // =====================================================================

    private void findViews() {
        clientNameEditText = findViewById(R.id.clientNameEditText);
        clientPhoneEditText = findViewById(R.id.clientPhoneEditText);
        carBrandSpinner = findViewById(R.id.carBrandSpinner);
        carModelEditText = findViewById(R.id.carModelEditText);
        plateNumberEditText = findViewById(R.id.plateNumberEditText);
        carYearEditText = findViewById(R.id.carYearEditText);
        mileageEditText = findViewById(R.id.mileageEditText);
        fuelRadioGroup = findViewById(R.id.fuelRadioGroup);
        receiveDateTextView = findViewById(R.id.receiveDateTextView);
        partsCostEditText = findViewById(R.id.partsCostEditText);
        descriptionEditText = findViewById(R.id.descriptionEditText);
        urgentSwitch = findViewById(R.id.urgentSwitch);
        discountSeekBar = findViewById(R.id.discountSeekBar);
        discountTextView = findViewById(R.id.discountTextView);
        costDetailsTextView = findViewById(R.id.costDetailsTextView);
        totalCostTextView = findViewById(R.id.totalCostTextView);
    }

    private void setupBrandSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, ServiceCatalog.CAR_BRANDS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        carBrandSpinner.setAdapter(adapter);
    }

    /** Creează câte un CheckBox pentru fiecare serviciu din catalog. */
    private void createServiceCheckBoxes() {
        LinearLayout servicesContainer = findViewById(R.id.servicesContainer);
        for (int i = 0; i < ServiceCatalog.SERVICE_NAMES.length; i++) {
            CheckBox checkBox = new CheckBox(this);
            checkBox.setText(ServiceCatalog.SERVICE_NAMES[i] + " — "
                    + ServiceCatalog.formatMoney(ServiceCatalog.SERVICE_PRICES[i]));
            checkBox.setTag(ServiceCatalog.SERVICE_NAMES[i]);   // păstrăm denumirea serviciului
            checkBox.setOnCheckedChangeListener((button, isChecked) -> updateTotalCost());
            servicesContainer.addView(checkBox);
            serviceCheckBoxes.add(checkBox);
        }
    }

    private void setupListeners() {
        Button pickDateButton = findViewById(R.id.pickDateButton);
        Button saveButton = findViewById(R.id.saveButton);
        Button cancelButton = findViewById(R.id.cancelButton);

        pickDateButton.setOnClickListener(v -> showDatePicker());
        saveButton.setOnClickListener(v -> saveOrder());
        cancelButton.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        // Switch – la schimbare se recalculează costul
        urgentSwitch.setOnCheckedChangeListener((button, isChecked) -> updateTotalCost());

        // SeekBar – reducerea de la 0 la 20%
        discountSeekBar.setMax(ServiceCatalog.MAX_DISCOUNT);
        discountSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateDiscountText();
                updateTotalCost();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        // Costul pieselor – recalculare la fiecare modificare a textului
        partsCostEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateTotalCost();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // =====================================================================
    //  DatePickerDialog – alegerea datei primirii
    // =====================================================================

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    receiveDate.set(year, month, dayOfMonth);
                    updateDateText();
                },
                receiveDate.get(Calendar.YEAR),
                receiveDate.get(Calendar.MONTH),
                receiveDate.get(Calendar.DAY_OF_MONTH));
        // Nu se poate alege o dată din viitor
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void updateDateText() {
        receiveDateTextView.setText("Data primirii: " + ServiceCatalog.formatDate(receiveDate.getTime()));
    }

    private void updateDiscountText() {
        discountTextView.setText(String.format(Locale.getDefault(),
                "Reducere pentru client: %d%%", discountSeekBar.getProgress()));
    }

    // =====================================================================
    //  Calculul costului total
    // =====================================================================

    private List<String> getSelectedServices() {
        List<String> selected = new ArrayList<>();
        for (CheckBox checkBox : serviceCheckBoxes) {
            if (checkBox.isChecked()) {
                selected.add((String) checkBox.getTag());
            }
        }
        return selected;
    }

    /** Costul pieselor introdus; 0 dacă câmpul e gol sau incorect. */
    private double readPartsCostOrZero() {
        try {
            return Double.parseDouble(textOf(partsCostEditText).replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Recalculează și afișează costul total la orice modificare a formularului. */
    private void updateTotalCost() {
        if (totalCostTextView == null || discountSeekBar == null) {
            return; // elementele încă nu sunt inițializate
        }
        double servicesSum = ServiceCatalog.calculateServicesSum(getSelectedServices());
        double partsCost = readPartsCostOrZero();
        boolean urgent = urgentSwitch.isChecked();
        int discount = discountSeekBar.getProgress();
        double total = ServiceCatalog.calculateTotal(servicesSum, partsCost, urgent, discount);

        StringBuilder details = new StringBuilder();
        details.append("Servicii: ").append(ServiceCatalog.formatMoney(servicesSum))
                .append("\nPiese: ").append(ServiceCatalog.formatMoney(partsCost));
        if (urgent) {
            details.append("\nAdaos urgență: +20%");
        }
        if (discount > 0) {
            details.append("\nReducere: −").append(discount).append("%");
        }
        costDetailsTextView.setText(details.toString());
        totalCostTextView.setText("Total: " + ServiceCatalog.formatMoney(total));
    }

    // =====================================================================
    //  Completarea formularului în modul „modificare”
    // =====================================================================

    private void fillForm(RepairOrder order) {
        clientNameEditText.setText(order.getClientName());
        clientPhoneEditText.setText(order.getClientPhone());
        carModelEditText.setText(order.getCarModel());
        plateNumberEditText.setText(order.getPlateNumber());
        carYearEditText.setText(String.valueOf(order.getCarYear()));
        mileageEditText.setText(String.valueOf(order.getMileage()));
        descriptionEditText.setText(order.getDescription());
        if (order.getPartsCost() > 0) {
            partsCostEditText.setText(String.valueOf(order.getPartsCost()));
        }
        urgentSwitch.setChecked(order.isUrgent());
        discountSeekBar.setProgress(order.getDiscountPercent());

        // Marca automobilului în Spinner
        int brandPosition = ServiceCatalog.CAR_BRANDS.length - 1; // „Altă marcă”
        for (int i = 0; i < ServiceCatalog.CAR_BRANDS.length; i++) {
            if (ServiceCatalog.CAR_BRANDS[i].equals(order.getCarBrand())) {
                brandPosition = i;
                break;
            }
        }
        carBrandSpinner.setSelection(brandPosition);

        // Tipul de combustibil în RadioGroup
        fuelRadioGroup.check(fuelToRadioId(order.getFuelType()));

        // Serviciile bifate
        List<String> services = order.getServicesList();
        for (CheckBox checkBox : serviceCheckBoxes) {
            checkBox.setChecked(services.contains((String) checkBox.getTag()));
        }

        // Data primirii
        Date date = ServiceCatalog.parseDate(order.getReceiveDate());
        if (date != null) {
            receiveDate.setTime(date);
        }
    }

    private int fuelToRadioId(String fuel) {
        if (ServiceCatalog.FUEL_DIESEL.equals(fuel)) {
            return R.id.fuelDieselRadioButton;
        } else if (ServiceCatalog.FUEL_HYBRID.equals(fuel)) {
            return R.id.fuelHybridRadioButton;
        } else if (ServiceCatalog.FUEL_ELECTRIC.equals(fuel)) {
            return R.id.fuelElectricRadioButton;
        }
        return R.id.fuelPetrolRadioButton;
    }

    private String radioIdToFuel(int radioId) {
        if (radioId == R.id.fuelDieselRadioButton) {
            return ServiceCatalog.FUEL_DIESEL;
        } else if (radioId == R.id.fuelHybridRadioButton) {
            return ServiceCatalog.FUEL_HYBRID;
        } else if (radioId == R.id.fuelElectricRadioButton) {
            return ServiceCatalog.FUEL_ELECTRIC;
        }
        return ServiceCatalog.FUEL_PETROL;
    }

    // =====================================================================
    //  Verificarea corectitudinii datelor
    // =====================================================================

    private static String textOf(EditText editText) {
        return editText.getText().toString().trim();
    }

    /**
     * Verifică toate câmpurile. Afișează eroarea lângă câmpul greșit
     * și returnează false dacă cel puțin un câmp nu este corect.
     */
    private boolean validateForm() {
        boolean valid = true;
        EditText firstInvalid = null;

        // 1. Câmpuri obligatorii + lungime minimă
        String clientName = textOf(clientNameEditText);
        if (clientName.isEmpty()) {
            clientNameEditText.setError("Introduceți numele clientului");
            valid = false;
            firstInvalid = clientNameEditText;
        } else if (clientName.length() < 3) {
            clientNameEditText.setError("Numele trebuie să conțină minimum 3 caractere");
            valid = false;
            firstInvalid = clientNameEditText;
        }

        // 2. Formatul numărului de telefon: 0XXXXXXXX sau +373XXXXXXXX
        String phone = textOf(clientPhoneEditText).replace(" ", "");
        if (phone.isEmpty()) {
            clientPhoneEditText.setError("Introduceți numărul de telefon");
            valid = false;
            if (firstInvalid == null) firstInvalid = clientPhoneEditText;
        } else if (!phone.matches("^(\\+373|0)\\d{8}$")) {
            clientPhoneEditText.setError("Format corect: 069123456 sau +37369123456");
            valid = false;
            if (firstInvalid == null) firstInvalid = clientPhoneEditText;
        }

        if (textOf(carModelEditText).isEmpty()) {
            carModelEditText.setError("Introduceți modelul automobilului");
            valid = false;
            if (firstInvalid == null) firstInvalid = carModelEditText;
        }

        // 3. Numărul de înmatriculare: 4–10 litere latine, cifre sau spații
        String plate = textOf(plateNumberEditText).toUpperCase(Locale.ROOT);
        if (plate.isEmpty()) {
            plateNumberEditText.setError("Introduceți numărul de înmatriculare");
            valid = false;
            if (firstInvalid == null) firstInvalid = plateNumberEditText;
        } else if (!plate.matches("^[A-Z0-9 ]{4,10}$")) {
            plateNumberEditText.setError("Doar litere latine și cifre, 4–10 caractere (ex.: ABC 123)");
            valid = false;
            if (firstInvalid == null) firstInvalid = plateNumberEditText;
        }

        // 4. Intervalul valorilor: anul fabricației
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        Integer year = parseIntOrNull(textOf(carYearEditText));
        if (year == null) {
            carYearEditText.setError("Introduceți anul fabricației");
            valid = false;
            if (firstInvalid == null) firstInvalid = carYearEditText;
        } else if (year < MIN_CAR_YEAR || year > currentYear) {
            carYearEditText.setError("Anul trebuie să fie între " + MIN_CAR_YEAR + " și " + currentYear);
            valid = false;
            if (firstInvalid == null) firstInvalid = carYearEditText;
        }

        // 5. Intervalul valorilor: kilometrajul
        Integer mileage = parseIntOrNull(textOf(mileageEditText));
        if (mileage == null) {
            mileageEditText.setError("Introduceți kilometrajul");
            valid = false;
            if (firstInvalid == null) firstInvalid = mileageEditText;
        } else if (mileage < 0 || mileage > MAX_MILEAGE) {
            mileageEditText.setError("Kilometrajul trebuie să fie între 0 și " + MAX_MILEAGE);
            valid = false;
            if (firstInvalid == null) firstInvalid = mileageEditText;
        }

        // 6. Costul pieselor (opțional, dar dacă e introdus – trebuie să fie corect)
        String partsText = textOf(partsCostEditText);
        if (!partsText.isEmpty()) {
            try {
                double parts = Double.parseDouble(partsText.replace(',', '.'));
                if (parts < 0 || parts > MAX_PARTS_COST) {
                    partsCostEditText.setError("Costul pieselor: de la 0 la 1 000 000 MDL");
                    valid = false;
                    if (firstInvalid == null) firstInvalid = partsCostEditText;
                }
            } catch (NumberFormatException e) {
                partsCostEditText.setError("Introduceți un număr corect");
                valid = false;
                if (firstInvalid == null) firstInvalid = partsCostEditText;
            }
        }

        if (firstInvalid != null) {
            firstInvalid.requestFocus();
        }

        // 7. Trebuie aleasă cel puțin o lucrare de reparație
        if (valid && getSelectedServices().isEmpty()) {
            Toast.makeText(this, "Selectați cel puțin un serviciu", Toast.LENGTH_LONG).show();
            valid = false;
        }

        // 8. Tipul de combustibil trebuie selectat
        if (valid && fuelRadioGroup.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "Selectați tipul de combustibil", Toast.LENGTH_LONG).show();
            valid = false;
        }

        return valid;
    }

    private static Integer parseIntOrNull(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // =====================================================================
    //  Salvarea în baza de date și returnarea rezultatului
    // =====================================================================

    private void saveOrder() {
        if (!validateForm()) {
            return;
        }

        RepairOrder order = editedOrder != null ? editedOrder : new RepairOrder();
        order.setClientName(textOf(clientNameEditText));
        order.setClientPhone(textOf(clientPhoneEditText).replace(" ", ""));
        order.setCarBrand(carBrandSpinner.getSelectedItem().toString());
        order.setCarModel(textOf(carModelEditText));
        order.setPlateNumber(textOf(plateNumberEditText).toUpperCase(Locale.ROOT));
        order.setCarYear(Integer.parseInt(textOf(carYearEditText)));
        order.setMileage(Integer.parseInt(textOf(mileageEditText)));
        order.setFuelType(radioIdToFuel(fuelRadioGroup.getCheckedRadioButtonId()));
        order.setServicesList(getSelectedServices());
        order.setDescription(textOf(descriptionEditText));
        order.setPartsCost(readPartsCostOrZero());
        order.setUrgent(urgentSwitch.isChecked());
        order.setDiscountPercent(discountSeekBar.getProgress());
        order.setReceiveDate(ServiceCatalog.formatDate(receiveDate.getTime()));

        double servicesSum = ServiceCatalog.calculateServicesSum(order.getServicesList());
        order.setTotalCost(ServiceCatalog.calculateTotal(servicesSum, order.getPartsCost(),
                order.isUrgent(), order.getDiscountPercent()));

        String message;
        if (editedOrder != null) {
            dbHelper.updateOrder(order);
            message = "Comanda a fost modificată";
        } else {
            order.setStatus(ServiceCatalog.STATUS_RECEIVED);
            long newId = dbHelper.insertOrder(order);
            if (newId == -1) {
                Toast.makeText(this, "Eroare la salvarea în baza de date", Toast.LENGTH_LONG).show();
                return;
            }
            message = "Comanda nouă a fost adăugată";
        }

        // Returnăm rezultatul Activity-ului precedent
        Intent resultIntent = new Intent();
        resultIntent.putExtra(EXTRA_RESULT_MESSAGE, message);
        setResult(RESULT_OK, resultIntent);
        finish();
    }
}
