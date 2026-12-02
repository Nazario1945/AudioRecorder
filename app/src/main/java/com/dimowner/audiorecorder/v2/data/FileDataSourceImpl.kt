/*
* Copyright 2024 Dmytro Ponomarenko
*
* Licensed under the Apache License, Version 2.0 (the "License");
* you may not use this file except in compliance with the License.
* You may obtain a copy of the License at
*
*     http://www.apache.org/licenses/LICENSE-2.0
*
* Unless required by applicable law or agreed to in writing, software
* distributed under the License is distributed on an "AS IS" BASIS,
* WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
* See the License for the specific language governing permissions and
* limitations under the License.
*/

package com.dimowner.audiorecorder.v2.data

import android.annotation.SuppressLint
import android.content.Context
import com.dimowner.audiorecorder.AppConstants
import com.dimowner.audiorecorder.exception.CantCreateFileException
import com.dimowner.audiorecorder.v2.data.extensions.createFile
import com.dimowner.audiorecorder.v2.data.extensions.deleteFileAndChildren
import com.dimowner.audiorecorder.v2.data.extensions.getPrivateMusicStorageDir
import com.dimowner.audiorecorder.v2.data.extensions.markFileAsDeleted
import com.dimowner.audiorecorder.v2.data.extensions.renameFileWithExtension
import com.dimowner.audiorecorder.v2.data.extensions.requestAllocateSpace
import com.dimowner.audiorecorder.v2.data.extensions.unmarkFileAsDeleted
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileDataSourceImpl @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val prefs: PrefsV2,
): FileDataSource {

    private fun resolveRecordDirectory(): File? {
        val customPath = prefs.getRecordsDirPath()
        if (customPath.isNotBlank()) {
            val custom = File(customPath)
            val ready = custom.exists() || custom.mkdirs()
            if (ready && custom.isDirectory && custom.canWrite()) {
                return custom
            }
            Timber.w("Custom records dir not usable: %s. Falling back to private dir.", customPath)
        }
        return getPrivateMusicStorageDir(context, AppConstants.RECORDS_DIR)
    }

    override fun getRecordingDir(): File? {
        return resolveRecordDirectory()
    }

    override fun createRecordFile(fileName: String): File {
        val dir = resolveRecordDirectory()
        val recordFile = dir?.let {
            try {
                createFile(it, fileName)
            } catch (e: IOException) {
                Timber.e(e, "Failed to create record file with name: %s in directory: %s", fileName, it.absolutePath)
                throw CantCreateFileException()
            }
        }
        if (recordFile != null) {
            return recordFile
        }
        throw CantCreateFileException()
    }

    override fun deleteRecordFile(path: String): Boolean {
        return deleteFileAndChildren(File(path))
    }

    override fun markAsRecordDeleted(path: String): String? {
        return markFileAsDeleted(File(path))?.absolutePath
    }

    override fun unmarkRecordAsDeleted(path: String): String? {
        return unmarkFileAsDeleted(File(path))?.absolutePath
    }

    override fun renameFile(path: String, newName: String): File? {
        return renameFileWithExtension(File(path), newName)
    }

    @SuppressLint("UsableSpace")
    override fun getAvailableSpace(): Long {
        return resolveRecordDirectory()?.usableSpace ?: 0
    }

    override fun requestSystemMoreMemory(context: Context, file: File, requiredSpace: Long) {
        requestAllocateSpace(context, file, requiredSpace)
    }
}
