package com.nska.app.ui

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class QuestTaskItem(
    val taskId: String = "",
    val title: String = "",
    val targetRepsOrTime: String = "",
    val rewardMinutes: Int = 0
)

class DailyQuestsActivity : AppCompatActivity() {

    companion object {
        private const val MAX_TASKS = 15
        private val BELT_OPTIONS = listOf("White", "Yellow", "Green", "Blue", "Brown", "Black")
        private val LEVEL_OPTIONS = listOf("Level 1", "Level 2", "Level 3", "Level 4")
    }

    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    private var academyId: String = ""
    private var selectedBelt: String = BELT_OPTIONS.first()
    private var selectedLevel: String = LEVEL_OPTIONS.first()
    private val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private val tasks = mutableListOf<QuestTaskItem>()
    private val completedIds = mutableSetOf<String>()
    private lateinit var adapter: QuestTaskAdapter

    private var tvQuestProgressSummary: TextView? = null
    private var pbQuestCompletion: ProgressBar? = null
    private var spBelt: Spinner? = null
    private var spLevel: Spinner? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        val layoutId = resources.getIdentifier("activity_daily_quests", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "Daily quests layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        tvQuestProgressSummary = findViewByName("tvQuestProgressSummary") as? TextView
        pbQuestCompletion = findViewByName("pbQuestCompletion") as? ProgressBar
        spBelt = findViewByName("spBelt") as? Spinner
        spLevel = findViewByName("spLevel") as? Spinner

        findViewByName("btnBack")?.setOnClickListener { finish() }

        setupBeltAndLevelDropdowns()

        adapter = QuestTaskAdapter(tasks, completedIds) { _, _ ->
            refreshQuestProgress()
        }

        val rvQuestTasks = findViewByName("rvQuestTasks") as? RecyclerView
        rvQuestTasks?.layoutManager = LinearLayoutManager(this)
        rvQuestTasks?.adapter = adapter

        findViewByName("btnAddQuestTask")?.setOnClickListener {
            if (tasks.size >= MAX_TASKS) {
                Toast.makeText(this, "Maximum $MAX_TASKS daily quests allowed.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            showAddQuestDialog()
        }

        findViewByName("btnSaveQuestProgress")?.setOnClickListener {
            saveQuestsToFirestore()
        }

        loadQuestsForSelection()
    }

    private fun setupBeltAndLevelDropdowns() {
        spBelt?.let { spinner ->
            spinner.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                BELT_OPTIONS
            )
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val chosen = BELT_OPTIONS.getOrElse(position) { BELT_OPTIONS.first() }
                    if (chosen != selectedBelt) {
                        selectedBelt = chosen
                        loadQuestsForSelection()
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }

        spLevel?.let { spinner ->
            spinner.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                LEVEL_OPTIONS
            )
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val chosen = LEVEL_OPTIONS.getOrElse(position) { LEVEL_OPTIONS.first() }
                    if (chosen != selectedLevel) {
                        selectedLevel = chosen
                        loadQuestsForSelection()
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
    }

    private fun findViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun questDocId(): String {
        val beltSlug = selectedBelt.lowercase(Locale.US).replace(" ", "_")
        val levelSlug = selectedLevel.lowercase(Locale.US).replace(" ", "_")
        return "${beltSlug}_${levelSlug}"
    }

    private fun loadQuestsForSelection() {
        completedIds.clear()
        if (academyId.isEmpty()) {
            seedDefaultQuestsForBeltLevel()
            return
        }

        firestore.collection("academies")
            .document(academyId)
            .collection("daily_quests")
            .document(questDocId())
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val rawTasks = doc.get("tasks") as? List<*>
                if (!rawTasks.isNullOrEmpty()) {
                    val parsed = mutableListOf<QuestTaskItem>()
                    for (entry in rawTasks) {
                        val map = entry as? Map<*, *> ?: continue
                        val title = (map["title"] as? String)?.trim().orEmpty()
                        if (title.isEmpty()) continue
                        parsed.add(
                            QuestTaskItem(
                                taskId = (map["taskId"] as? String)?.ifBlank { null }
                                    ?: UUID.randomUUID().toString(),
                                title = title,
                                targetRepsOrTime = (map["targetRepsOrTime"] as? String)?.trim()
                                    .orEmpty()
                                    .ifBlank { "1 Set" },
                                rewardMinutes = ((map["rewardMinutes"] as? Number)?.toInt() ?: 5)
                            )
                        )
                        if (parsed.size >= MAX_TASKS) break
                    }
                    if (parsed.isNotEmpty()) {
                        tasks.clear()
                        tasks.addAll(parsed)
                        adapter.notifyDataSetChanged()
                        refreshQuestProgress()
                        return@addOnSuccessListener
                    }
                }
                seedDefaultQuestsForBeltLevel()
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                seedDefaultQuestsForBeltLevel()
            }
    }

    private fun seedDefaultQuestsForBeltLevel() {
        tasks.clear()
        val levelNum = selectedLevel.removePrefix("Level ").trim().toIntOrNull() ?: 1
        val multiplier = levelNum.coerceIn(1, 4)

        val baseList = listOf(
            QuestTaskItem("t1", "Horse Stance (Ma Bu) Hold", "${2 * multiplier} Mins", 5 * multiplier),
            QuestTaskItem("t2", "Straight Punches & Palm Strikes", "${20 * multiplier} Reps", 5),
            QuestTaskItem("t3", "Front & Side Kick Drills", "${15 * multiplier} Reps", 5),
            QuestTaskItem("t4", "Bow Stance (Gong Bu) Transitions", "${15 * multiplier} Reps", 5),
            QuestTaskItem("t5", "Core Conditioning & Plank Hold", "${1 + multiplier} Mins", 5),
            QuestTaskItem("t6", "Guard & Footwork Movement", "${2 * multiplier} Mins", 5),
            QuestTaskItem("t7", "Elbow & Knee Strike Combos", "${15 * multiplier} Reps", 5),
            QuestTaskItem("t8", "Flexibility & Leg Stretch", "${2 * multiplier} Mins", 5),
            QuestTaskItem("t9", "Basic Form / Pattern Run-Through", "${multiplier} Rounds", 5),
            QuestTaskItem("t10", "Controlled Breathing & Cool-Down", "2 Mins", 5)
        )

        tasks.addAll(baseList.take(MAX_TASKS))
        adapter.notifyDataSetChanged()
        refreshQuestProgress()
    }

    private fun showAddQuestDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etTitle = EditText(this).apply { hint = "Quest / Drill Title" }
        val etTarget = EditText(this).apply { hint = "Target (e.g. 40 Reps or 5 Mins)" }
        val etReward = EditText(this).apply {
            hint = "Practice Minutes (e.g. 10)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        listOf(etTitle, etTarget, etReward).forEach { container.addView(it) }

        AlertDialog.Builder(this)
            .setTitle("Add Daily Quest ($selectedBelt • $selectedLevel)")
            .setView(container)
            .setPositiveButton("Add") { _, _ ->
                if (tasks.size >= MAX_TASKS) {
                    Toast.makeText(this, "Maximum $MAX_TASKS tasks allowed.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val title = etTitle.text.toString().trim()
                if (title.isEmpty()) {
                    Toast.makeText(this, "Enter quest title", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val item = QuestTaskItem(
                    taskId = UUID.randomUUID().toString(),
                    title = title,
                    targetRepsOrTime = etTarget.text.toString().trim().ifBlank { "1 Set" },
                    rewardMinutes = etReward.text.toString().trim().toIntOrNull() ?: 5
                )
                tasks.add(item)
                adapter.notifyItemInserted(tasks.size - 1)
                refreshQuestProgress()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveQuestsToFirestore() {
        val doneCount = completedIds.size
        val earnedMins = tasks.filter { completedIds.contains(it.taskId) }.sumOf { it.rewardMinutes }
        val trimmedTasks = tasks.take(MAX_TASKS)

        if (academyId.isEmpty()) {
            Toast.makeText(
                this,
                "Saved locally: $doneCount/${trimmedTasks.size} quests ($earnedMins min logged)",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        val serializedTasks = trimmedTasks.map { item ->
            mapOf(
                "taskId" to item.taskId,
                "title" to item.title,
                "targetRepsOrTime" to item.targetRepsOrTime,
                "rewardMinutes" to item.rewardMinutes,
                "completed" to completedIds.contains(item.taskId)
            )
        }

        val payload = mapOf(
            "belt" to selectedBelt,
            "level" to selectedLevel,
            "date" to todayKey,
            "completedCount" to doneCount,
            "totalTasks" to trimmedTasks.size,
            "earnedMinutes" to earnedMins,
            "tasks" to serializedTasks,
            "updatedAt" to System.currentTimeMillis()
        )

        firestore.collection("academies")
            .document(academyId)
            .collection("daily_quests")
            .document(questDocId())
            .set(payload)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                Toast.makeText(
                    this,
                    "Saved ($selectedBelt • $selectedLevel): $doneCount/${trimmedTasks.size} quests ($earnedMins min)",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun refreshQuestProgress() {
        val total = tasks.size
        val done = tasks.count { completedIds.contains(it.taskId) }
        val mins = tasks.filter { completedIds.contains(it.taskId) }.sumOf { it.rewardMinutes }
        val pct = if (total > 0) ((done * 100) / total) else 0
        tvQuestProgressSummary?.text = "$selectedBelt • $selectedLevel • $done/$total Tasks • $mins Min"
        pbQuestCompletion?.progress = pct
    }

    private class QuestTaskAdapter(
        private val items: List<QuestTaskItem>,
        private val doneSet: MutableSet<String>,
        private val onToggle: (QuestTaskItem, Boolean) -> Unit
    ) : RecyclerView.Adapter<QuestTaskAdapter.VH>() {

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private fun findId(name: String): Int {
                return itemView.resources.getIdentifier(name, "id", itemView.context.packageName)
            }

            val tvQuestTitle: TextView? = itemView.findViewById(findId("tvQuestTitle"))
            val tvQuestTargetAndReward: TextView? = itemView.findViewById(findId("tvQuestTargetAndReward"))
            val cbQuestDone: CheckBox? = itemView.findViewById(findId("cbQuestDone"))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val context = parent.context
            val layoutRes = context.resources.getIdentifier(
                "item_quest_task",
                "layout",
                context.packageName
            )
            val resolvedLayout = if (layoutRes != 0) layoutRes else android.R.layout.simple_list_item_1
            val view = LayoutInflater.from(context).inflate(resolvedLayout, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.tvQuestTitle?.text = item.title
            holder.tvQuestTargetAndReward?.text = "${item.targetRepsOrTime} • +${item.rewardMinutes} Min"

            holder.cbQuestDone?.setOnCheckedChangeListener(null)
            holder.cbQuestDone?.isChecked = doneSet.contains(item.taskId)
            holder.cbQuestDone?.setOnCheckedChangeListener { _, checked ->
                if (checked) doneSet.add(item.taskId) else doneSet.remove(item.taskId)
                onToggle(item, checked)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
