package eu.bi0space.dt.faaast.service.smt.process.fixture.faaast;

import de.fraunhofer.iosb.ilt.faaast.service.ServiceContext;
import de.fraunhofer.iosb.ilt.faaast.service.assetconnection.AssetConnectionManager;
import de.fraunhofer.iosb.ilt.faaast.service.config.CoreConfig;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpoint;
import de.fraunhofer.iosb.ilt.faaast.service.endpoint.http.HttpEndpointConfig;
import de.fraunhofer.iosb.ilt.faaast.service.exception.ConfigurationException;
import de.fraunhofer.iosb.ilt.faaast.service.exception.EndpointException;
import de.fraunhofer.iosb.ilt.faaast.service.util.PortHelper;
import eu.bi0space.dt.faaast.service.smt.process.fixture.faaast.persistence.PersistenceListener;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


public class ServiceContextFixture {

    public static ServiceContext get(PersistenceListener persistenceListener) throws ConfigurationException, EndpointException {
        ServiceContext serviceContextMock = mock();
        when(serviceContextMock.getPersistence()).thenReturn(persistenceListener);

        AssetConnectionManager assetConnectionManager = new AssetConnectionManager(CoreConfig.DEFAULT, List.of(), mock());
        when(serviceContextMock.getAssetConnectionManager()).thenReturn(assetConnectionManager);

        when(serviceContextMock.getEndpoints()).thenReturn(List.of(prepareHttpEndpoint(serviceContextMock)));

        return serviceContextMock;
    }

    private static HttpEndpoint prepareHttpEndpoint(ServiceContext serviceContext) throws EndpointException {
        HttpEndpoint httpEndpoint = new HttpEndpoint();
        httpEndpoint.init(CoreConfig.DEFAULT, HttpEndpointConfig.builder().port(PortHelper.findFreePort()).ssl(false).sni(false).build(), serviceContext);
        httpEndpoint.start();
        return httpEndpoint;
    }
}
