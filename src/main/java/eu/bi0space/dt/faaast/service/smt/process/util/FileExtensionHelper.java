/*
 * Copyright (c) 2024 Fraunhofer IOSB, eine rechtlich nicht selbstaendige
 * Einrichtung der Fraunhofer-Gesellschaft zur Foerderung der angewandten
 * Forschung e.V.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package eu.bi0space.dt.faaast.service.smt.process.util;

import de.fraunhofer.iosb.ilt.faaast.service.model.TypedInMemoryFile;
import de.fraunhofer.iosb.ilt.faaast.service.util.StringHelper;
import java.util.Objects;
import org.apache.tika.Tika;
import org.apache.tika.config.TikaConfig;
import org.apache.tika.mime.MimeTypes;


/**
 * Helper class for working with file extensions.
 */
public class FileExtensionHelper {
    private static final String DEFAULT_IMAGE_EXTENSION = ".img";
    private static final TikaConfig TIKA_CONFIG = TikaConfig.getDefaultConfig();
    private static final MimeTypes MIME_TYPES = TIKA_CONFIG.getMimeRepository();
    private static final Tika TIKA = new Tika();

    private FileExtensionHelper() {}


    /**
     * Determines the file extension of an image based on provided mime-type, if not present based on content and finally
     * falls back to .img.
     *
     * @param file the file information
     * @return the file extensions include ., e.g., {@code .img}
     */
    public static String determineFileExtensionForImage(TypedInMemoryFile file) {
        String effectiveMime = null;

        if (!StringHelper.isBlank(file.getContentType())) {
            effectiveMime = file.getContentType();
        }
        else if (Objects.nonNull(file.getContent()) && file.getContent().length > 0) {
            effectiveMime = TIKA.detect(file.getContent());
        }
        if (!StringHelper.isBlank(effectiveMime)) {
            try {
                String ext = MIME_TYPES.forName(effectiveMime).getExtension();
                if (!StringHelper.isBlank(ext)) {
                    return ext;
                }
            }
            catch (Exception e) {
                // intentionally left empty
            }
        }
        return DEFAULT_IMAGE_EXTENSION;

    }
}
