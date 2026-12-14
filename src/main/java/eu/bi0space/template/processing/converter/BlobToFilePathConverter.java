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
package eu.bi0space.template.processing.converter;

import de.fraunhofer.iosb.ilt.faaast.service.filestorage.FileStorage;
import de.fraunhofer.iosb.ilt.faaast.service.model.InMemoryFile;
import de.fraunhofer.iosb.ilt.faaast.service.model.TypedInMemoryFile;
import de.fraunhofer.iosb.ilt.faaast.service.model.exception.PersistenceException;
import eu.bi0space.template.processing.exception.TemplateException;
import eu.bi0space.template.processing.util.FileExtensionHelper;
import java.util.Set;
import org.eclipse.digitaltwin.aas4j.v3.model.Blob;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;


public class BlobToFilePathConverter implements ConditionalGenericConverter {

    private final FileStorage<?> fileStorage;

    public BlobToFilePathConverter(FileStorage<?> fileStorage) {
        this.fileStorage = fileStorage;
    }


    @Override
    public Set<ConvertiblePair> getConvertibleTypes() {
        return Set.of(new ConvertiblePair(Blob.class, String.class));
    }


    @Override
    public boolean matches(TypeDescriptor source, TypeDescriptor target) {
        return Blob.class.isAssignableFrom(source.getObjectType()) && String.class.isAssignableFrom(target.getObjectType());
    }


    @Override
    public Object convert(Object value, TypeDescriptor source, TypeDescriptor target) {
        Blob valueBlob = (Blob) value;
        if (value == null) {
            return null;
        }
        // TODO reminder: i could not convert blob to file.
        //      reason: we would need to use $this for that, and $this does not use these converters. it just copies the properties.
        InMemoryFile tag = TypedInMemoryFile.builder()
                .content(valueBlob.getValue())
                .path("./tag" + FileExtensionHelper.determineFileExtensionForImage(valueBlob))
                .build();

        try {
            fileStorage.save(tag);
        }
        catch (PersistenceException e) {
            throw new TemplateException(String.format("Could not convert Blob to File path: Could not save Blob %s of type %s into file storage", valueBlob.getIdShort(),
                    valueBlob.getContentType()), e);
        }

        return tag.getPath();
    }
}
