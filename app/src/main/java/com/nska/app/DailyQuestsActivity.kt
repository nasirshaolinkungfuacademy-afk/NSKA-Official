package com.nska.app.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.UUID

data class QuestTaskItem(
    val taskId: String = "",
    val title: String = "",
    val targetRepsOrTime: String = "",
    val rewardMinutes: Int = 0
)

class DailyQuestsActivity : AppCompatActivity() {

    private val tasks = mutableListOf<QuestTaskItem>()
    private val completedIds = mutableSetOf<String>()
    private lateinit var adapter: QuestTaskAdapter

    private var tvQuestProgressSummary: TextView? = null
    private var pbQuestCompletion: ProgressBar? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_daily_quests", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "Daily quests layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        tvQuestProgressSummary = findViewByName("tvQuestProgressSummary") as? TextView
        pbQuestCompletion = findViewByName("pbQuestCompletion") as? ProgressBar

        findViewByName("btnBack")?.setOnClickListener { finish() }

        adapter = QuestTaskAdapter(tasks, completedIds) { _, _ ->
            refreshQuestProgress()
        }

        val rvQuestTasks = findViewByName("rvQuestTasks") as? RecyclerView
        rvQuestTasks?.layoutManager = LinearLayoutManager(this)
        rvQuestTasks?.adapter = adapter

        findViewByName("btnAddQuestTask")?.setOnClickListener {
            showAddQuestDialog()
        }

        findViewByName("btnSaveQuestProgress")?.setOnClickListener {
            val doneCount = completedIds.size
            val earnedMins = tasks.filter { completedIds.contains(it.taskId) }.sumOf { it.rewardMinutes }
            Toast.makeText(
                this,
                "Saved: $doneCount/${tasks.size} quests ($earnedMins min logged)",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }

        seedInitialQuests()
        refreshQuestProgress()
    }

    private fun findViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun seedInitialQuests() {
        tasks.addAll(
            listOf(
                QuestTaskItem("q1", "Horse Stance (Ma Bu) Hold", "3 Mins", 10),
                QuestTaskItem("q2", "Straight Punches & Palm Strikes", "50 Reps", 10),
                QuestTaskItem("q3", "Front & Side Kick Drills", "30 Reps", 10)
            )
        )
        adapter.notifyDataSetChanged()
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
            .setTitle("Add Daily Quest")
            .setView(container)
            .setPositiveButton("Add") { _, _ ->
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

    private fun refreshQuestProgress() {
        val total = tasks.size
        val done = tasks.count { completedIds.contains(it.taskId) }
        val mins = tasks.filter { completedIds.contains(it.taskId) }.sumOf { it.rewardMinutes }
        val pct = if (total > 0) ((done * 100) / total) else 0
        tvQuestProgressSummary?.text = "$done/$total Tasks Completed • $mins Min Logged"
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
