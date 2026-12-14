package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityLeaderboardBinding
import com.nska.app.databinding.ItemLeaderboardRowBinding

data class StudentModel(
    val id: String = "",
    val fullName: String = "",
    val name: String = "",
    val studentCode: String = "",
    val phone: String = "",
    val style: String = "",
    val branchName: String = "",
    val beltRank: String = "",
    val monthlyFee: Double = 0.0,
    val pendingDue: Double = 0.0,
    val practiceMinutes: Int = 0,
    val streakDays: Int = 0
) {
    val displayName: String
        get() = fullName.ifBlank { name }
}

class LeaderboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaderboardBinding

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""
    private var academyName: String = ""

    private val leaders = mutableListOf<StudentModel>()
    private lateinit var adapter: LeaderboardAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLeaderboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        academyName = intent.getStringExtra("ACADEMY_NAME")
            ?.trim()
            .orEmpty()
            .ifEmpty { prefs.getString("academy_name", "").orEmpty().trim() }

        binding.btnBack.setOnClickListener {
            finish()
        }

        adapter = LeaderboardAdapter(leaders)

        binding.rvLeaderboard.layoutManager = LinearLayoutManager(this)
        binding.rvLeaderboard.adapter = adapter

        binding.btnShareLeaderboard.setOnClickListener {
            shareStandings()
        }

        loadStandings()
    }

    private fun loadStandings() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            binding.tvTopChampionName.text = "No warriors ranked yet"
            return
        }

        firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) {
                    return@addOnSuccessListener
                }

                val list = mutableListOf<StudentModel>()

                for (doc in snap.documents) {
                    val student = doc
                        .toObject(StudentModel::class.java)
                        ?.copy(id = doc.id)

                    if (student != null) {
                        list.add(student)
                    }
                }

                list.sortByDescending { it.practiceMinutes }

                leaders.clear()
                leaders.addAll(list)

                val top = leaders.firstOrNull()

                binding.tvTopChampionName.text =
                    if (top != null) {
                        val displayName = top.displayName.ifBlank { "Warrior" }
                        "$displayName (${top.practiceMinutes} min)"
                    } else {
                        "No warriors ranked yet"
                    }

                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) {
                    return@addOnFailureListener
                }
                Toast.makeText(
                    this,
                    "Failed to load leaderboard: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun shareStandings() {
        val header = if (academyName.isNotBlank()) {
            "$academyName — PRACTICE LEADERBOARD\n\n"
        } else {
            "PRACTICE LEADERBOARD\n\n"
        }
        val sb = StringBuilder(header)

        if (leaders.isEmpty()) {
            sb.append("No warriors ranked yet.")
        } else {
            leaders.take(10).forEachIndexed { index, student ->
                val name = student.displayName.ifBlank { "Warrior" }
                val beltPart = if (student.beltRank.isNotBlank()) " (${student.beltRank})" else ""
                sb.append(
                    "#${index + 1} $name — ${student.practiceMinutes} min$beltPart\n"
                )
            }
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sb.toString().trim())
        }

        startActivity(
            Intent.createChooser(intent, "Share Leaderboard")
        )
    }

    private class LeaderboardAdapter(
        private val items: List<StudentModel>
    ) : RecyclerView.Adapter<LeaderboardAdapter.VH>() {

        class VH(
            val binding: ItemLeaderboardRowBinding
        ) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int
        ): VH {
            val b = ItemLeaderboardRowBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return VH(b)
        }

        override fun onBindViewHolder(
            holder: VH,
            position: Int
        ) {
            val student = items[position]
            val b = holder.binding

            b.tvLeaderboardRankBadge.text = "#${position + 1}"

            b.tvLeaderboardWarriorName.text = student.displayName.ifBlank { "Warrior" }

            b.tvLeaderboardWarriorMeta.text =
                listOf(
                    student.beltRank,
                    "${student.streakDays}d streak"
                )
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")

            b.tvLeaderboardStreak.text =
                "${student.streakDays} day streak"

            b.tvLeaderboardPointsBadge.text =
                "${student.practiceMinutes} MIN"
        }

        override fun getItemCount(): Int = items.size
    }
}
