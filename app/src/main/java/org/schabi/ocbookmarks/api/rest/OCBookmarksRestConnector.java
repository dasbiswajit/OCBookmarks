package org.schabi.ocbookmarks.api.rest;

import android.util.Log;

import androidx.annotation.NonNull;

import com.nextcloud.android.sso.QueryParam;
import com.nextcloud.android.sso.aidl.NextcloudRequest;
import com.nextcloud.android.sso.api.NextcloudAPI;
import com.nextcloud.android.sso.api.Response;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.schabi.ocbookmarks.api.rest.exceptions.RequestException;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collection;

/**
 * Created by the-scrabi on 14.05.17.
 * Modified by @dasbiswajit on 14.04.2019
 */


public class OCBookmarksRestConnector {
    private String apiRootUrl = "";
    private final NextcloudAPI nextcloudAPI;
    String TAG = this.getClass().toString();

    /**
     * @param nextcloudAPI will be used if not null instead of traditional user / password authentication
     */
    public OCBookmarksRestConnector(NextcloudAPI nextcloudAPI) {
        this.nextcloudAPI = nextcloudAPI;
        // host is defined by SingleSignOnAccount
        apiRootUrl = "/index.php/apps/bookmarks/public/rest/v2";
    }

    /**
     * Sending SSO fancy way
     */
    public JSONObject sendWithSSO(@NonNull String methode, @NonNull String relativeUrl, @NonNull Collection<QueryParam> parameter) throws RequestException {
        if (this.nextcloudAPI == null) {
            Log.e(TAG,"API not set up.");
            throw new RequestException("Trying to send request via SSO, but API is null.", RequestException.ERROR.API_NOT_SET_UP);
        }

        Log.i(TAG,"API is already set up");
        NextcloudRequest request = new NextcloudRequest
                .Builder()
                .setMethod(methode)
                .setUrl(apiRootUrl + relativeUrl)
                .setParameter(parameter)
                .build();
        try {
            Response response = nextcloudAPI.performNetworkRequestV2(request);

            Log.e(TAG, response.getPlainHeaders().toString());

            final StringBuilder result = new StringBuilder();
            final BufferedReader rd = new BufferedReader(new InputStreamReader(response.getBody()));
            String line;
            while ((line = rd.readLine()) != null) {
                result.append(line);
            }
            response.getBody().close();

            return parseJson(methode, apiRootUrl + relativeUrl, result.toString());
        } catch (Exception e) {
            if(e.getMessage().contains("status-code: 302")) {
                throw new RequestException(RequestException.ERROR.BOOKMARK_NOT_INSTALLED);
            }
            e.printStackTrace();
            throw new RequestException(e);
        }
    }

    private JSONObject parseJson(String methode, String url, String response) throws RequestException {

        JSONObject data = null;
        if("GET".equals(methode) && url.endsWith("/folder")) {
            JSONObject array = null;
            try {
                data = new JSONObject(response);
//                data = new JSONObject();
//                data.put("data", array);
            } catch (JSONException je) {
                throw new RequestException("Parsing error, maybe owncloud does not support bookmark api", je);
            }
            return data;
        }
        if ("GET".equals(methode) && url.endsWith("/tag")) {
            // we have to handle GET /tag different:
            // https://github.com/nextcloud/bookmarks#list-all-tags
            JSONArray array = null;
            try {
                array = new JSONArray(response);
                data = new JSONObject();
                data.put("data", array);
            } catch (JSONException je) {
                throw new RequestException("Parsing error, maybe owncloud does not support bookmark api", je);
            }
            return data;
        } else if ("PUT".equals(methode)) {
            try {
                data = new JSONObject(response);
                return data.getJSONObject("item");
            } catch (JSONException je) {
                throw new RequestException("Parsing error, maybe owncloud does not support bookmark api", je);
            }
        } else {

            try {
                data = new JSONObject(response);
            } catch (JSONException je) {
                throw new RequestException("Parsing error, maybe owncloud does not support bookmark api", je);
            }

            try {
                if (!data.getString("status").equals("success")) {
                    throw new RequestException("Error bad request: " + url);
                }
            } catch (JSONException e) {
                throw new RequestException("Error bad request: " + url, e);
            }
            return data;
        }
    }

    // +++++++++++++++++
    // +   bookmarks   +
    // +++++++++++++++++


    /**
     * This is a function to get the first bookmarks.
     * This assures us that the bookmark app is avaliable on the server
     * while not gathering every bookmark. Only one query is made.
     * @return
     * @throws RequestException
     */
    public JSONArray testAPI() throws RequestException {
        try {
            JSONArray bookmarks = new JSONArray();

            Collection<QueryParam> parameter = new ArrayList<>();
            parameter.add(new QueryParam("page", "1"));
            parameter.add(new QueryParam("limit", "10"));
            JSONObject now = sendWithSSO("GET", "/bookmark", parameter);
            JSONArray data = now.getJSONArray("data");
            for (int i = 0; i < data.length(); i++) {
                JSONObject bm = (JSONObject) data.get(i);
                bookmarks.put(bm);
            }
            return bookmarks;
        } catch (JSONException e) {
            throw new RequestException("Could not parse data", e);
        }
    }
}
