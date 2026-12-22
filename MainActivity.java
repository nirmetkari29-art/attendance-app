package com.example.monthlyattendance;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.io.IOException;
import android.graphics.Color;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    DB db;
    TextView dateText, summary, records;
    Button exportButton;
    EditText dutyInput, noteInput;
    Spinner statusSpinner, shiftSpinner, postSpinner;
    String[] shifts = {"A (8 hours)", "B (8 hours)", "C (8 hours)",
        "A+B (12 hours)", "B+C (12 hours)", "G (12 hours)", "G (8 hours)",
        "G (4 hours)", "G (2 hours)"};
    Calendar selected = Calendar.getInstance();
    String[] statuses = {"Present / उपस्थित", "Absent / गैरहजर", "Leave / रजा"};
    int green = Color.rgb(30, 130, 75);

    int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        db = new DB(this);
        render();
        refresh();
    }

    TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(Color.rgb(35,45,55));
        if (bold) t.setTypeface(null, Typeface.BOLD);
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18), dp(14), dp(18), dp(20));
        return l;
    }

    void render() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = column();
        root.setBackgroundColor(Color.rgb(247,249,250));
        scroll.addView(root);

        TextView title = text("Monthly Attendance", 25, true);
        title.setTextColor(green); root.addView(title);
        root.addView(text("मासिक हजेरी आणि रोजची ड्युटी नोंद", 15, false));
        root.addView(text("Date / तारीख", 16, true));

        dateText = text("", 17, true);
        dateText.setBackgroundColor(Color.WHITE);
        dateText.setPadding(dp(12), dp(13), dp(12), dp(13));
        root.addView(dateText);
        dateText.setOnClickListener(v -> new DatePickerDialog(this,
            (view, year, month, day) -> {
                selected.set(year, month, day);
                updateDate();
            }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH),
            selected.get(Calendar.DAY_OF_MONTH)).show());
        updateDate();

        root.addView(text("Attendance / हजेरी", 16, true));
        statusSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, statuses);
        statusSpinner.setAdapter(adapter);
        root.addView(statusSpinner);

        root.addView(text("Shift / शिफ्ट", 16, true));
        shiftSpinner = new Spinner(this);
        shiftSpinner.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, shifts));
        root.addView(shiftSpinner);

        root.addView(text("Post Code / पोस्ट कोड", 16, true));
        postSpinner = new Spinner(this);
        ArrayList<String> postCodes = new ArrayList<>();
        postCodes.add("-----");
        for (int i = 1; i <= 54; i++) postCodes.add("C-" + i);
        postCodes.add("Reliever");
        postSpinner.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, postCodes));
        root.addView(postSpinner);

        root.addView(text("Duty Name / ड्युटीचे नाव", 16, true));
        dutyInput = new EditText(this);
        dutyInput.setSingleLine(true);
        dutyInput.setHint("उदा. Excavation Duty");
        root.addView(dutyInput);

        root.addView(text("Remarks / अधिक माहिती (Optional)", 16, true));
        noteInput = new EditText(this);
        noteInput.setHint("आज कोणते काम केले ते लिहा");
        noteInput.setMinLines(2);
        noteInput.setGravity( android.view.Gravity.TOP );
        root.addView(noteInput);

        Button save = new Button(this);
        save.setText("Save Attendance / हजेरी सेव्ह करा");
        save.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green));
        save.setTextColor(Color.WHITE);
        root.addView(save);
        save.setOnClickListener(v -> saveRecord());

        root.addView(text("Monthly Summary / महिन्याचा रिपोर्ट", 19, true));
        summary = text("", 15, false);
        summary.setBackgroundColor(Color.WHITE);
        summary.setPadding(dp(12), dp(12), dp(12), dp(12));
        root.addView(summary);

        root.addView(text("Saved Records / सेव्ह केलेल्या नोंदी", 19, true));
        records = text("", 14, false);
        records.setBackgroundColor(Color.WHITE);
        records.setPadding(dp(12), dp(12), dp(12), dp(12));
        root.addView(records);

        exportButton = new Button(this);
        exportButton.setText("Export Full Duty Month to Excel / Excel रिपोर्ट डाउनलोड करा");
        root.addView(exportButton);
        exportButton.setOnClickListener(v -> exportExcel());

        setContentView(scroll);
    }

    void updateDate() {
        SimpleDateFormat f = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        dateText.setText(f.format(selected.getTime()) + "  ▾");
    }

    String dateKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(selected.getTime());
    }

    void saveRecord() {
        String duty = dutyInput.getText().toString().trim();
        String note = noteInput.getText().toString().trim();
        String status = statuses[statusSpinner.getSelectedItemPosition()].split(" /")[0];
        if (duty.isEmpty()) {
            dutyInput.setError("Enter duty name / ड्युटीचे नाव लिहा");
            return;
        }
        String shift = shifts[shiftSpinner.getSelectedItemPosition()];
        String postCode = postSpinner.getSelectedItem().toString();
        db.save(dateKey(), status, duty, note, shift, postCode);
        Toast.makeText(this, "Saved / सेव्ह झाले", Toast.LENGTH_SHORT).show();
        dutyInput.setText(""); noteInput.setText("");
        postSpinner.setSelection(0);
        refresh();
    }

    void refresh() {
        Calendar start = (Calendar) selected.clone();
        if (start.get(Calendar.DAY_OF_MONTH) < 21) start.add(Calendar.MONTH, -1);
        start.set(Calendar.DAY_OF_MONTH, 21);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.MONTH, 1);
        end.set(Calendar.DAY_OF_MONTH, 20);
        String startDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(start.getTime());
        String endDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(end.getTime());
        int p=0, a=0, l=0;
        Cursor c = db.getDutyPeriod(startDate, endDate);
        StringBuilder out = new StringBuilder();
        while(c.moveToNext()) {
            String date=c.getString(0), status=c.getString(1), duty=c.getString(2), note=c.getString(3);
            String shift=c.getString(4), postCode=c.getString(5);
            if(status.equals("Present")) p++;
            else if(status.equals("Absent")) a++;
            else l++;
            out.append(date).append("  •  ").append(status).append("\n")
               .append("Shift: ").append(shift).append("\n")
               .append("Post Code: ").append(postCode).append("\n")
               .append("Duty: ").append(duty).append("\n");
            if(note != null && !note.isEmpty()) out.append("Note: ").append(note).append("\n");
            out.append("\n");
        }
        c.close();
        summary.setText("Present / उपस्थित: " + p + "\nAbsent / गैरहजर: " + a +
            "\nLeave / रजा: " + l + "\nTotal entries / एकूण नोंदी: " + (p+a+l));
        records.setText(out.length()==0 ? "No records for this month / या महिन्यात नोंदी नाहीत" : out.toString());
    }


    void exportExcel() {
        Calendar start = (Calendar) selected.clone();
        if (start.get(Calendar.DAY_OF_MONTH) < 21) start.add(Calendar.MONTH, -1);
        start.set(Calendar.DAY_OF_MONTH, 21);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.MONTH, 1);
        end.set(Calendar.DAY_OF_MONTH, 20);

        String startDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(start.getTime());
        String endDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(end.getTime());
        Cursor c = db.getDutyPeriod(startDate, endDate);

        ArrayList<String[]> rows = new ArrayList<>();
        int p=0, a=0, l=0;
        while(c.moveToNext()) {
            String date = c.getString(0);
            String status = c.getString(1);
            String duty = c.getString(2);
            String note = c.getString(3);
            String shift = c.getString(4);
            String postCode = c.getString(5);
            if(status.equals("Present")) p++;
            else if(status.equals("Absent")) a++;
            else if(status.equals("Leave")) l++;
            String day = "";
            try {
                Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date);
                day = new SimpleDateFormat("EEEE", Locale.getDefault()).format(d);
            } catch(Exception ignored) {}
            rows.add(new String[]{date, day, status, shift, postCode, duty, note == null ? "" : note});
        }
        c.close();

        try {
            byte[] workbook = makeXlsx(rows, p, a, l, startDate, endDate);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            intent.putExtra(Intent.EXTRA_TITLE, "Monthly_Attendance_" + startDate + "_to_" + endDate + ".xlsx");
            pendingWorkbook = workbook;
            startActivityForResult(intent, 501);
        } catch(Exception e) {
            Toast.makeText(this, "Excel export failed / रिपोर्ट तयार झाली नाही", Toast.LENGTH_LONG).show();
        }
    }

    byte[] pendingWorkbook;

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if(requestCode == 501 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                Uri uri = data.getData();
                OutputStream out = getContentResolver().openOutputStream(uri);
                if(out != null) {
                    out.write(pendingWorkbook);
                    out.close();
                    Toast.makeText(this, "Excel file saved / Excel फाईल सेव्ह झाली", Toast.LENGTH_LONG).show();
                }
            } catch(Exception e) {
                Toast.makeText(this, "Could not save Excel file / सेव्ह करता आले नाही", Toast.LENGTH_LONG).show();
            } finally {
                pendingWorkbook = null;
            }
        }
    }

    String xml(String value) {
        if(value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }

    String cell(int row, int col, String value) {
        String ref = colName(col) + row;
        return "<c r=\"" + ref + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">" +
            xml(value) + "</t></is></c>";
    }

    String colName(int n) {
        StringBuilder b = new StringBuilder();
        while(n > 0) {
            int r = (n - 1) % 26;
            b.insert(0, (char)('A' + r));
            n = (n - 1) / 26;
        }
        return b.toString();
    }

    byte[] makeXlsx(ArrayList<String[]> rows, int p, int a, int l, String start, String end) throws Exception {
        StringBuilder sheet = new StringBuilder();
        sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sheet.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
        sheet.append("<row r=\"1\">").append(cell(1,1,"MONTHLY ATTENDANCE / मासिक हजेरी")).append("</row>");
        sheet.append("<row r=\"2\">").append(cell(2,1,"Duty Period / ड्युटी कालावधी: " + start + " to " + end)).append("</row>");
        sheet.append("<row r=\"3\">").append(cell(3,1,"Present / उपस्थित: " + p))
            .append(cell(3,2,"Absent / गैरहजर: " + a))
            .append(cell(3,3,"Leave / रजा: " + l)).append("</row>");
        sheet.append("<row r=\"5\">")
            .append(cell(5,1,"Date / तारीख"))
            .append(cell(5,2,"Day / वार"))
            .append(cell(5,3,"Attendance / हजेरी"))
            .append(cell(5,4,"Shift / शिफ्ट"))
            .append(cell(5,5,"Post Code / पोस्ट कोड"))
            .append(cell(5,6,"Duty Name / ड्युटीचे नाव"))
            .append(cell(5,7,"Remarks / नोंद")).append("</row>");
        int r = 6;
        for(String[] row : rows) {
            sheet.append("<row r=\"" + r + "\">");
            for(int col=1; col<=7; col++) sheet.append(cell(r, col, row[col-1]));
            sheet.append("</row>");
            r++;
        }
        sheet.append("</sheetData></worksheet>");

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bytes);
        putZip(zip, "[Content_Types].xml",
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
            "</Types>");
        putZip(zip, "_rels/.rels",
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
            "</Relationships>");
        putZip(zip, "xl/workbook.xml",
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets><sheet name=\"Attendance\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
        putZip(zip, "xl/_rels/workbook.xml.rels",
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
            "</Relationships>");
        putZip(zip, "xl/worksheets/sheet1.xml", sheet.toString());
        zip.close();
        return bytes.toByteArray();
    }

    void putZip(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    class DB extends SQLiteOpenHelper {
        DB(Activity a) { super(a, "attendance.db", null, 2); }
        public void onCreate(SQLiteDatabase d) {
            d.execSQL("CREATE TABLE attendance (date TEXT PRIMARY KEY, status TEXT, duty TEXT, note TEXT, shift TEXT DEFAULT 'A (8 hours)', post_code TEXT DEFAULT '-----')");
        }
        public void onUpgrade(SQLiteDatabase d, int oldV, int newV) {
            if (oldV < 2) {
                d.execSQL("ALTER TABLE attendance ADD COLUMN shift TEXT DEFAULT 'A (8 hours)'");
                d.execSQL("ALTER TABLE attendance ADD COLUMN post_code TEXT DEFAULT '-----'");
            }
        }
        void save(String date, String status, String duty, String note, String shift, String postCode) {
            ContentValues v = new ContentValues();
            v.put("date", date); v.put("status", status); v.put("duty", duty); v.put("note", note);
            v.put("shift", shift); v.put("post_code", postCode);
            getWritableDatabase().insertWithOnConflict("attendance", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        }
        Cursor getDutyPeriod(String startDate, String endDate) {
            return getReadableDatabase().rawQuery(
                "SELECT date,status,duty,note,shift,post_code FROM attendance WHERE date >= ? AND date <= ? ORDER BY date DESC",
                new String[]{startDate, endDate});
        }
    }
}
