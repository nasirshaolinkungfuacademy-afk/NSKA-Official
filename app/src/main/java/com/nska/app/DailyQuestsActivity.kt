package com.nska.app.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.nska.app.databinding.ActivityDailyQuestsBinding
import com.nska.app.databinding.ItemQuestTaskBinding
import com.nska.app.model.QuestTaskItem
import java.util.UUID

class DailyQuestsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDailyQuestsBinding
    private val tasks = mutableListOf<QuestTaskItem>()
    private val completedIds = mutableSetOf<String>()
    private lateinit var adapter: QuestTaskAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDailyQuestsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = QuestTaskAdapter(tasks, completedIds) { _, _ ->
            refreshQuestProgress()
        }
        binding.rvQuestTasks.layoutManager = LinearLayoutManager(this)
        binding.rvQuestTasks.adapter = adapter

        binding.btnAddQuestTask.setOnClickListener {
            showAddQuestDialog()
        }

        binding.btnSaveQuestProgress.setOnClickListener {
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
        binding.tvQuestProgressSummary.text = "$done/$total Tasks Completed • $mins Min Logged"
        binding.pbQuestCompletion.progress = pct
    }

    private class QuestTaskAdapter(
        private val items: List<QuestTaskItem>,
        private val doneSet: MutableSet<String>,
        private val onToggle: (QuestTaskItem, Boolean) -> Unit
    ) : RecyclerView.Adapter<QuestTaskAdapter.VH>() {

        class VH(val binding: ItemQuestTaskBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemQuestTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val b = holder.binding
            b.tvQuestTitle.text = item.title
            b.tvQuestTargetAndReward.text = "${item.targetRepsOrTime} • +${item.rewardMinutes} Min"

            b.cbQuestDone.setOnCheckedChangeListener(null)
            b.cbQuestDone.isChecked = doneSet.contains(item.taskId)
            b.cbQuestDone.setOnCheckedChangeListener { _, checked ->
                if (checked) doneSet.add(item.taskId) else doneSet.remove(item.taskId)
                onToggle(item, checked)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
