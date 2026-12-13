package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityLeaderboardBinding
import com.nska.app.databinding.ItemLeaderboardRowBinding

class LeaderboardActivity : AppCompatActivity() {

private lateinit var binding: ActivityLeaderboardBinding

private val auth by lazy { FirebaseAuth.getInstance() }
private val firestore by lazy { FirebaseFirestore.getInstance() }

private val leaders = mutableListOf<StudentModel>()
private lateinit var adapter: LeaderboardAdapter

private fun academyDocRef() =
    firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    binding = ActivityLeaderboardBinding.inflate(layoutInflater)
    setContentView(binding.root)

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

    academyDocRef()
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

            list.sortByDescending {
                it.practiceMinutes
            }

            leaders.clear()
            leaders.addAll(list)

            val top = leaders.firstOrNull()

            binding.tvTopChampionName.text =
                if (top != null) {
                    "${top.fullName} (${top.practiceMinutes} min)"
                } else {
                    "No warriors ranked yet"
                }

            adapter.notifyDataSetChanged()
        }
}

private fun shareStandings() {

    val sb = StringBuilder(
        "WARRIOR PRACTICE LEADERBOARD\n\n"
    )

    leaders.take(10).forEachIndexed { index, student ->

        sb.append(
            "#${index + 1} ${student.fullName} — " +
                "${student.practiceMinutes} min " +
                "(${student.beltRank})\n"
        )
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            sb.toString().trim()
        )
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

        b.tvLeaderboardWarriorName.text = student.fullName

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
