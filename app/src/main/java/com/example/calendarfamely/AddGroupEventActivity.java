package com.example.calendarfamely;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarfamely.events.model.Event;
import com.example.calendarfamely.events.ui.adapters.MemberSelectAdapter;
import com.example.calendarfamely.events.ui.view.SimpleCalendarView;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class AddGroupEventActivity extends AppCompatActivity {

    private static final String TAG = "AddGroupEventActivity";
    private String groupId;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private SimpleCalendarView simpleCalendarView;
    private TextView monthYearText, tvSelectedDateHeader, tvMembersHeader;
    private SwitchMaterial switchAllMembers, switchIndividualMembers;
    private RecyclerView recyclerViewMembers;
    private MemberSelectAdapter memberAdapter;
    private Calendar displayedDate = Calendar.getInstance();
    private List<Object> displayList = new ArrayList<>();

    private TextInputEditText etEventName, etEventTime, etEventDescription;
    private MaterialButton btnPublishEvent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_group_event);

        groupId = getIntent().getStringExtra("GROUP_ID");
        if (groupId == null || groupId.isEmpty()) {
            Toast.makeText(this, "Ошибка: ID группы не найден", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initViews();
        setupListeners();
        setupRecyclerView();
        updateCalendar();
    }

    private void initViews() {
        simpleCalendarView = findViewById(R.id.simple_calendar_view);
        monthYearText = findViewById(R.id.month_year_text);
        tvSelectedDateHeader = findViewById(R.id.tv_selected_date_header);
        switchAllMembers = findViewById(R.id.switch_all_members);
        switchIndividualMembers = findViewById(R.id.switch_individual_members);
        recyclerViewMembers = findViewById(R.id.recycler_view_members);
        tvMembersHeader = findViewById(R.id.tv_members_header);
        etEventName = findViewById(R.id.et_event_name);
        btnPublishEvent = findViewById(R.id.btn_publish_event);
        etEventTime = findViewById(R.id.et_event_time);
        etEventDescription = findViewById(R.id.et_event_description);

        // ВАЖНО: Мы изменили ID кнопки выхода на iv_back в XML, чтобы было как в AddAdult
        // Убедись, что XML обновлен, иначе тут будет краш (NullPointerException)
    }
    private void setupListeners() {
        // Кнопка Назад (в XML теперь это iv_back)
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());

        findViewById(R.id.prev_month_button).setOnClickListener(v -> {
            displayedDate.add(Calendar.MONTH, -1);
            updateCalendar();
            // TalkBack: Озвучиваем смену месяца
            monthYearText.announceForAccessibility(getString(R.string.a11y_month_display, monthYearText.getText()));
        });

        findViewById(R.id.next_month_button).setOnClickListener(v -> {
            displayedDate.add(Calendar.MONTH, 1);
            updateCalendar();
            // TalkBack: Озвучиваем смену месяца
            monthYearText.announceForAccessibility(getString(R.string.a11y_month_display, monthYearText.getText()));
        });

        simpleCalendarView.setOnDateSelectedListener(day -> {
            displayedDate.set(Calendar.DAY_OF_MONTH, day);
            updateSelectedDateHeader();
            // TalkBack: Озвучиваем выбранную дату (текст берем из заголовка)
            tvSelectedDateHeader.announceForAccessibility(tvSelectedDateHeader.getText());
        });

        etEventTime.setOnClickListener(v -> showTimePickerDialog());

        switchAllMembers.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && buttonView.isPressed()) {
                switchIndividualMembers.setChecked(false);
                recyclerViewMembers.setVisibility(View.GONE);
                tvMembersHeader.setVisibility(View.GONE);
                // TalkBack: сообщаем, что список скрыт
                buttonView.announceForAccessibility(getString(R.string.a11y_members_list_hidden));
            }
        });

        switchIndividualMembers.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && buttonView.isPressed()) {
                switchAllMembers.setChecked(false);
                recyclerViewMembers.setVisibility(View.VISIBLE);
                tvMembersHeader.setVisibility(View.VISIBLE);

                // TalkBack: сообщаем, что список появился
                buttonView.announceForAccessibility(getString(R.string.a11y_members_list_shown));

                if (displayList.isEmpty()) {
                    loadGroupMembers();
                }
            } else if (!isChecked) {
                recyclerViewMembers.setVisibility(View.GONE);
                tvMembersHeader.setVisibility(View.GONE);
            }
        });

        btnPublishEvent.setOnClickListener(v -> publishEvent());
    }
    private void showTimePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(this, (view, hourOfDay, minuteOfHour) -> {
            String time = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minuteOfHour);
            etEventTime.setText(time);
        }, hour, minute, true);

        timePickerDialog.show();
    }

    private void publishEvent() {
        String eventName = etEventName.getText().toString().trim();
        if (eventName.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_empty_name), Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, getString(R.string.error_user_not_found), Toast.LENGTH_SHORT).show();
            return;
        }

        btnPublishEvent.setEnabled(false);

        db.collection("users_family").document(currentUser.getUid()).get().addOnSuccessListener(userDoc -> {
            if (!userDoc.exists()) {
                Toast.makeText(this, getString(R.string.error_user_not_found), Toast.LENGTH_SHORT).show();
                btnPublishEvent.setEnabled(true);
                return;
            }

            String creatorName = userDoc.getString("username");
            String selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(displayedDate.getTime());
            String eventTime = etEventTime.getText().toString().trim();
            String eventDescription = etEventDescription.getText().toString().trim();

            Event newEvent = new Event();
            newEvent.setName(eventName);
            newEvent.setDate(selectedDate);
            newEvent.setTime(eventTime);
            newEvent.setDescription(eventDescription);
            newEvent.setGroupId(groupId);
            newEvent.setCreatorId(currentUser.getUid());
            newEvent.setCreatorName(creatorName);
            newEvent.setCreationTimestamp(Timestamp.now());
            newEvent.setType("event");

            if (switchAllMembers.isChecked()) {
                newEvent.setForAll(true);
            } else {
                newEvent.setForAll(false);
                List<String> selectedMemberIds = new ArrayList<>();
                for (Object item : displayList) {
                    if (item instanceof Member) {
                        Member member = (Member) item;
                        if (member.isSelected()) {
                            selectedMemberIds.add(member.getId());
                        }
                    }
                }
                if (selectedMemberIds.isEmpty()) {
                    Toast.makeText(this, getString(R.string.error_select_one_member), Toast.LENGTH_SHORT).show();
                    btnPublishEvent.setEnabled(true);
                    return;
                }
                newEvent.setParticipants(selectedMemberIds);
            }

            db.collection("event_family").add(newEvent)
                    .addOnSuccessListener(documentReference -> {
                        Toast.makeText(this, getString(R.string.msg_event_published), Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, getString(R.string.error_publish_failed, e.getMessage()), Toast.LENGTH_SHORT).show();
                        btnPublishEvent.setEnabled(true);
                    });

        }).addOnFailureListener(e -> {
            Toast.makeText(this, getString(R.string.error_user_not_found), Toast.LENGTH_SHORT).show();
            btnPublishEvent.setEnabled(true);
        });
    }
    private void setupRecyclerView() {
        memberAdapter = new MemberSelectAdapter(this, displayList);
        recyclerViewMembers.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewMembers.setAdapter(memberAdapter);
    }

    private void loadGroupMembers() {
        db.collection("groups").document(groupId).get().addOnSuccessListener(groupDoc -> {
            if (!groupDoc.exists()) {
                Toast.makeText(this, "Не удалось найти группу", Toast.LENGTH_SHORT).show();
                return;
            }

            String creatorId = groupDoc.getString("creatorId");
            List<Map<String, Object>> membersFromDb = (List<Map<String, Object>>) groupDoc.get("members");
            if (membersFromDb == null) return;

            List<Task<DocumentSnapshot>> userTasks = new ArrayList<>();
            for (Map<String, Object> memberMap : membersFromDb) {
                String userId = (String) memberMap.get("userId");
                if (userId != null) {
                    userTasks.add(db.collection("users_family").document(userId).get());
                }
            }

            Tasks.whenAllSuccess(userTasks).addOnSuccessListener(userDocs -> {
                List<Member> allMembers = new ArrayList<>();
                for (Object doc : userDocs) {
                    DocumentSnapshot userDoc = (DocumentSnapshot) doc;
                    if (userDoc.exists()) {
                        String role = "";
                        if (userDoc.getId().equals(creatorId)) {
                            role = "creator";
                        } else {
                            for (Map<String, Object> memberMap : membersFromDb) {
                                if (userDoc.getId().equals(memberMap.get("userId"))) {
                                    role = (String) memberMap.get("role");
                                    break;
                                }
                            }
                        }
                        allMembers.add(new Member(
                                userDoc.getId(),
                                userDoc.getString("username"),
                                userDoc.getString("photoUrl"),
                                role
                        ));
                    }
                }
                updateAdapterWithHierarchy(allMembers, creatorId);
            });
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Ошибка загрузки участников", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Error fetching group members", e);
        });
    }

    private void updateAdapterWithHierarchy(List<Member> allMembers, String creatorId) {
        List<Member> admins = allMembers.stream()
                .filter(m -> "creator".equalsIgnoreCase(m.getRole()) || "admin".equalsIgnoreCase(m.getRole()))
                .collect(Collectors.toList());

        List<Member> regulars = allMembers.stream()
                .filter(m -> m.getRole() == null || (!"creator".equalsIgnoreCase(m.getRole()) && !"admin".equalsIgnoreCase(m.getRole())))
                .collect(Collectors.toList());

        Collections.sort(admins, (o1, o2) -> {
            if (o1.getId().equals(creatorId)) return -1;
            if (o2.getId().equals(creatorId)) return 1;
            return o1.getName().compareTo(o2.getName());
        });

        displayList.clear();
        if (!admins.isEmpty()) {
            displayList.add(getString(R.string.section_admins)); // Замена хардкода
            displayList.addAll(admins);
        }
        if (!regulars.isEmpty()) {
            displayList.add(getString(R.string.section_participants)); // Замена хардкода
            displayList.addAll(regulars);
        }
        memberAdapter.notifyDataSetChanged();
    }

    private void updateCalendar() {
        SimpleDateFormat monthYearFormat = new SimpleDateFormat("LLLL yyyy", new Locale("ru"));
        String monthName = monthYearFormat.format(displayedDate.getTime());
        monthName = monthName.substring(0, 1).toUpperCase() + monthName.substring(1);
        monthYearText.setText(monthName);
        simpleCalendarView.setDisplayedDate(displayedDate);
    }

    private void updateSelectedDateHeader() {
        SimpleDateFormat fullDateFormat = new SimpleDateFormat("d MMMM yyyy", new Locale("ru"));
        String dateStr = fullDateFormat.format(displayedDate.getTime());
        // Используем ресурс строки с плейсхолдером (%1$s)
        String headerText = getString(R.string.header_selected_date, dateStr);
        tvSelectedDateHeader.setText(headerText);
        tvSelectedDateHeader.setVisibility(View.VISIBLE);
    }
}