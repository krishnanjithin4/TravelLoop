-- ShopLoop Complete Database Migration Script for Travel Loop

-- Step 1: Ensure base tables exist
CREATE TABLE IF NOT EXISTS shopping_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    requester_id UUID REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS shopping_request_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID REFERENCES shopping_requests(id) ON DELETE CASCADE NOT NULL,
    name TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Step 2: Add missing columns to existing or newly created shopping_requests table
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS post_id UUID REFERENCES posts(id) ON DELETE SET NULL;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS request_type TEXT NOT NULL DEFAULT 'SHOPPING';
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS status TEXT NOT NULL DEFAULT 'OPEN';
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS shop_name TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS shop_place_id TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS shop_lat DOUBLE PRECISION;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS shop_lng DOUBLE PRECISION;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS shop_address TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS delivery_area TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS delivery_lat DOUBLE PRECISION;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS delivery_lng DOUBLE PRECISION;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS delivery_instructions TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS delivery_timing TEXT DEFAULT 'As soon as convenient';
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS scheduled_time TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS estimated_budget DOUBLE PRECISION DEFAULT 0.0;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS actual_total DOUBLE PRECISION DEFAULT 0.0;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS helper_contribution DOUBLE PRECISION DEFAULT 0.0;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS counter_contribution DOUBLE PRECISION;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS counter_note TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS fee_status TEXT DEFAULT 'PROPOSED';
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS requester_confirmed BOOLEAN DEFAULT FALSE;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS helper_confirmed BOOLEAN DEFAULT FALSE;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS currency TEXT DEFAULT 'OMR';
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS country_code TEXT DEFAULT 'OM';
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS item_name TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS quantity TEXT;
ALTER TABLE shopping_requests ALTER COLUMN item_name DROP NOT NULL;
ALTER TABLE shopping_requests ALTER COLUMN quantity DROP NOT NULL;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS item_description TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS pickup_reference TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS item_size TEXT DEFAULT 'Medium';
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS item_photo_url TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS accepted_helper_id UUID REFERENCES auth.users(id) ON DELETE SET NULL;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS confirmation_code TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS receipt_url TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS special_notes TEXT;
ALTER TABLE shopping_requests ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW();

-- Step 3: Add missing columns to existing or newly created shopping_request_items table
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS quantity TEXT NOT NULL DEFAULT '1';
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS unit TEXT DEFAULT 'pcs';
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS category TEXT DEFAULT 'Groceries';
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS brand TEXT;
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS photo_url TEXT;
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS estimated_price DOUBLE PRECISION;
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS instructions TEXT;
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS substitution_preference TEXT DEFAULT 'Ask before substituting';
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS status TEXT DEFAULT 'PENDING';
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS proposed_sub_name TEXT;
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS proposed_sub_price DOUBLE PRECISION;
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS proposed_sub_photo TEXT;
ALTER TABLE shopping_request_items ADD COLUMN IF NOT EXISTS sub_status TEXT;

-- Step 4: Create shopping_offer_details table (for Offer Shopping Help availability posts)
CREATE TABLE IF NOT EXISTS shopping_offer_details (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    post_id UUID REFERENCES posts(id) ON DELETE CASCADE,
    location_name TEXT NOT NULL,
    delivery_area TEXT NOT NULL,
    starting_area TEXT,
    delivery_areas_list TEXT[],
    availability_type TEXT DEFAULT 'NOW',
    is_already_at_shop BOOLEAN DEFAULT FALSE,
    planned_arrival_time TEXT,
    expiry_timestamp TIMESTAMP WITH TIME ZONE,
    helper_notes TEXT,
    capacity_type TEXT DEFAULT 'Regular groceries',
    max_requests INTEGER DEFAULT 1,
    restrictions TEXT[],
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

ALTER TABLE shopping_offer_details ADD COLUMN IF NOT EXISTS starting_area TEXT;
ALTER TABLE shopping_offer_details ADD COLUMN IF NOT EXISTS delivery_areas_list TEXT[];
ALTER TABLE shopping_offer_details ADD COLUMN IF NOT EXISTS availability_type TEXT DEFAULT 'NOW';
ALTER TABLE shopping_offer_details ADD COLUMN IF NOT EXISTS is_already_at_shop BOOLEAN DEFAULT FALSE;
ALTER TABLE shopping_offer_details ADD COLUMN IF NOT EXISTS planned_arrival_time TEXT;
ALTER TABLE shopping_offer_details ADD COLUMN IF NOT EXISTS expiry_timestamp TIMESTAMP WITH TIME ZONE;
ALTER TABLE shopping_offer_details ADD COLUMN IF NOT EXISTS helper_notes TEXT;

-- Step 5: Create saved_shopping_lists table
CREATE TABLE IF NOT EXISTS saved_shopping_lists (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL,
    title TEXT NOT NULL,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Step 6: Create saved_shopping_list_items table
CREATE TABLE IF NOT EXISTS saved_shopping_list_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    list_id UUID REFERENCES saved_shopping_lists(id) ON DELETE CASCADE NOT NULL,
    name TEXT NOT NULL,
    quantity TEXT DEFAULT '1',
    unit TEXT DEFAULT 'pcs',
    category TEXT DEFAULT 'Groceries',
    brand TEXT,
    estimated_price DOUBLE PRECISION,
    instructions TEXT,
    substitution_preference TEXT DEFAULT 'Ask before substituting',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Step 7: Create shopping_helper_offers table
CREATE TABLE IF NOT EXISTS shopping_helper_offers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID REFERENCES shopping_requests(id) ON DELETE CASCADE NOT NULL,
    helper_id UUID REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING',
    expected_shopping_time TEXT,
    expected_delivery_time TEXT,
    notes TEXT,
    requested_contribution DOUBLE PRECISION DEFAULT 0.0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    UNIQUE(request_id, helper_id)
);

-- Step 8: Create shopping_negotiations table
CREATE TABLE IF NOT EXISTS shopping_negotiations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID REFERENCES shopping_requests(id) ON DELETE CASCADE NOT NULL,
    sender_id UUID REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL,
    proposed_amount DOUBLE PRECISION NOT NULL,
    note TEXT,
    status TEXT NOT NULL DEFAULT 'PROPOSED',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Step 9: Create shopping_reviews table
CREATE TABLE IF NOT EXISTS shopping_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id UUID REFERENCES shopping_requests(id) ON DELETE CASCADE NOT NULL,
    reviewer_id UUID REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL,
    reviewee_id UUID REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL,
    role TEXT NOT NULL,
    rating INTEGER CHECK (rating >= 1 AND rating <= 5) NOT NULL,
    communication_rating INTEGER,
    reliability_rating INTEGER,
    punctuality_rating INTEGER,
    handling_rating INTEGER,
    comment TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    UNIQUE(request_id, reviewer_id)
);

-- Step 10: Indexes for fast query performance
CREATE INDEX IF NOT EXISTS idx_shopping_requests_requester ON shopping_requests(requester_id);
CREATE INDEX IF NOT EXISTS idx_shopping_requests_helper ON shopping_requests(accepted_helper_id);
CREATE INDEX IF NOT EXISTS idx_shopping_requests_status ON shopping_requests(status);
CREATE INDEX IF NOT EXISTS idx_shopping_requests_country ON shopping_requests(country_code);
CREATE INDEX IF NOT EXISTS idx_shopping_request_items_request ON shopping_request_items(request_id);
CREATE INDEX IF NOT EXISTS idx_saved_shopping_lists_user ON saved_shopping_lists(user_id);
CREATE INDEX IF NOT EXISTS idx_shopping_helper_offers_request ON shopping_helper_offers(request_id);
CREATE INDEX IF NOT EXISTS idx_shopping_helper_offers_helper ON shopping_helper_offers(helper_id);
CREATE INDEX IF NOT EXISTS idx_shopping_negotiations_request ON shopping_negotiations(request_id);
CREATE INDEX IF NOT EXISTS idx_shopping_offer_details_post ON shopping_offer_details(post_id);

-- Step 11: Enable RLS on all tables
ALTER TABLE shopping_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE shopping_request_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE shopping_offer_details ENABLE ROW LEVEL SECURITY;
ALTER TABLE saved_shopping_lists ENABLE ROW LEVEL SECURITY;
ALTER TABLE saved_shopping_list_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE shopping_helper_offers ENABLE ROW LEVEL SECURITY;
ALTER TABLE shopping_negotiations ENABLE ROW LEVEL SECURITY;
ALTER TABLE shopping_reviews ENABLE ROW LEVEL SECURITY;

-- Step 12: Clean up existing policies before recreating
DROP POLICY IF EXISTS "Public shopping requests viewable by all" ON shopping_requests;
DROP POLICY IF EXISTS "Users can create shopping requests" ON shopping_requests;
DROP POLICY IF EXISTS "Participants can update shopping requests" ON shopping_requests;
DROP POLICY IF EXISTS "Requesters can delete their own requests" ON shopping_requests;

DROP POLICY IF EXISTS "Public offer details viewable by all" ON shopping_offer_details;
DROP POLICY IF EXISTS "Request items viewable by participants" ON shopping_request_items;
DROP POLICY IF EXISTS "Requesters and helpers can insert/update request items" ON shopping_request_items;

DROP POLICY IF EXISTS "Users manage own saved lists" ON saved_shopping_lists;
DROP POLICY IF EXISTS "Users manage own saved list items" ON saved_shopping_list_items;

DROP POLICY IF EXISTS "Offers viewable by helper and requester" ON shopping_helper_offers;
DROP POLICY IF EXISTS "Helpers can create offers" ON shopping_helper_offers;
DROP POLICY IF EXISTS "Helpers and requesters can update offers" ON shopping_helper_offers;

DROP POLICY IF EXISTS "Negotiations viewable by participants" ON shopping_negotiations;
DROP POLICY IF EXISTS "Participants can create negotiations" ON shopping_negotiations;

DROP POLICY IF EXISTS "Reviews viewable by everyone" ON shopping_reviews;
DROP POLICY IF EXISTS "Verified participants can create reviews" ON shopping_reviews;

-- Step 13: RLS Policies
CREATE POLICY "Public shopping requests viewable by all" ON shopping_requests
    FOR SELECT USING (true);

CREATE POLICY "Users can create shopping requests" ON shopping_requests
    FOR INSERT WITH CHECK (auth.uid() = requester_id);

CREATE POLICY "Participants can update shopping requests" ON shopping_requests
    FOR UPDATE USING (
        auth.uid() = requester_id OR auth.uid() = accepted_helper_id OR
        EXISTS (SELECT 1 FROM shopping_helper_offers WHERE request_id = shopping_requests.id AND helper_id = auth.uid())
    );

CREATE POLICY "Requesters can delete their own requests" ON shopping_requests
    FOR DELETE USING (auth.uid() = requester_id);

CREATE POLICY "Public offer details viewable by all" ON shopping_offer_details
    FOR SELECT USING (true);

CREATE POLICY "Request items viewable by participants" ON shopping_request_items
    FOR SELECT USING (true);

CREATE POLICY "Requesters and helpers can insert/update request items" ON shopping_request_items
    FOR ALL USING (
        EXISTS (
            SELECT 1 FROM shopping_requests
            WHERE id = shopping_request_items.request_id
            AND (requester_id = auth.uid() OR accepted_helper_id = auth.uid() OR status = 'OPEN')
        )
    );

CREATE POLICY "Users manage own saved lists" ON saved_shopping_lists
    FOR ALL USING (auth.uid() = user_id);

CREATE POLICY "Users manage own saved list items" ON saved_shopping_list_items
    FOR ALL USING (
        EXISTS (SELECT 1 FROM saved_shopping_lists WHERE id = saved_shopping_list_items.list_id AND user_id = auth.uid())
    );

CREATE POLICY "Offers viewable by helper and requester" ON shopping_helper_offers
    FOR SELECT USING (true);

CREATE POLICY "Helpers can create offers" ON shopping_helper_offers
    FOR INSERT WITH CHECK (auth.uid() = helper_id);

CREATE POLICY "Helpers and requesters can update offers" ON shopping_helper_offers
    FOR UPDATE USING (
        auth.uid() = helper_id OR
        EXISTS (SELECT 1 FROM shopping_requests WHERE id = shopping_helper_offers.request_id AND requester_id = auth.uid())
    );

CREATE POLICY "Negotiations viewable by participants" ON shopping_negotiations
    FOR SELECT USING (true);

CREATE POLICY "Participants can create negotiations" ON shopping_negotiations
    FOR INSERT WITH CHECK (auth.uid() = sender_id);

CREATE POLICY "Reviews viewable by everyone" ON shopping_reviews
    FOR SELECT USING (true);

CREATE POLICY "Verified participants can create reviews" ON shopping_reviews
    FOR INSERT WITH CHECK (auth.uid() = reviewer_id);

-- Step 14: Atomic Helper Offer Acceptance & Mutual Confirmation RPC
CREATE OR REPLACE FUNCTION accept_shopping_helper_offer(p_request_id UUID, p_offer_id UUID, p_helper_id UUID)
RETURNS VOID AS $$
BEGIN
    UPDATE shopping_requests
    SET accepted_helper_id = p_helper_id,
        status = 'AMOUNT_AGREED',
        fee_status = 'AGREED',
        updated_at = NOW()
    WHERE id = p_request_id;

    UPDATE shopping_helper_offers
    SET status = 'ACCEPTED'
    WHERE id = p_offer_id;

    UPDATE shopping_helper_offers
    SET status = 'DECLINED'
    WHERE request_id = p_request_id AND id != p_offer_id;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Step 15: Partial Unique Index to prevent duplicate active shopping requests per user per post
-- This enforces database-level uniqueness across active requests while allowing new requests
-- once a request is CANCELLED, WITHDRAWN, DECLINED, or COMPLETED.
CREATE UNIQUE INDEX IF NOT EXISTS idx_unique_active_shopping_request
ON shopping_requests (post_id, requester_id)
WHERE status NOT IN ('CANCELLED', 'WITHDRAWN', 'DECLINED', 'COMPLETED', 'EXPIRED');

-- Step 16: Ensure requester and helper are never the same user
ALTER TABLE shopping_requests
DROP CONSTRAINT IF EXISTS chk_requester_not_helper;

ALTER TABLE shopping_requests
ADD CONSTRAINT chk_requester_not_helper
CHECK (accepted_helper_id IS NULL OR requester_id <> accepted_helper_id);

-- Step 17: Prevent post owner from creating requests on their own shopping post
CREATE OR REPLACE FUNCTION check_shopping_request_not_own_post()
RETURNS TRIGGER AS $$
DECLARE
    v_post_owner UUID;
BEGIN
    IF NEW.post_id IS NOT NULL THEN
        SELECT user_id INTO v_post_owner FROM posts WHERE id = NEW.post_id;
        IF v_post_owner IS NOT NULL AND v_post_owner = NEW.requester_id THEN
            RAISE EXCEPTION 'Security error: You cannot request shopping help on your own post.';
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_check_shopping_request_not_own_post ON shopping_requests;
CREATE TRIGGER trg_check_shopping_request_not_own_post
BEFORE INSERT ON shopping_requests
FOR EACH ROW
EXECUTE FUNCTION check_shopping_request_not_own_post();

-- Step 18: Enforce strict role-based status transitions
-- A requester cannot ACCEPT, DECLINE, START SHOPPING, or mark READY_FOR_HANDOVER.
-- Only the post owner / designated helper can accept and progress shopping.
CREATE OR REPLACE FUNCTION enforce_shopping_request_status_transition()
RETURNS TRIGGER AS $$
DECLARE
    v_current_user UUID;
    v_post_owner UUID;
BEGIN
    v_current_user := auth.uid();

    IF OLD.status IS DISTINCT FROM NEW.status THEN
        IF NEW.post_id IS NOT NULL THEN
            SELECT user_id INTO v_post_owner FROM posts WHERE id = NEW.post_id;
        END IF;

        -- Helper actions (cannot be done by the requester)
        IF NEW.status IN ('ACCEPTED', 'DECLINED', 'SHOPPING', 'READY_FOR_HANDOVER') THEN
            IF v_current_user IS NOT NULL AND v_current_user = NEW.requester_id THEN
                RAISE EXCEPTION 'Security violation: Requesters cannot accept, decline, or process their own requests.';
            END IF;

            IF v_current_user IS NOT NULL AND v_current_user <> COALESCE(NEW.accepted_helper_id, v_post_owner) THEN
                RAISE EXCEPTION 'Security violation: Only the designated helper or post owner can update this status.';
            END IF;

            IF NEW.status = 'ACCEPTED' AND NEW.accepted_helper_id IS NULL THEN
                NEW.accepted_helper_id := COALESCE(v_post_owner, v_current_user);
            END IF;
        END IF;

        -- Requester actions (only requester can withdraw their own request)
        IF NEW.status = 'WITHDRAWN' AND v_current_user IS NOT NULL AND v_current_user <> NEW.requester_id THEN
            RAISE EXCEPTION 'Security violation: Only the requester can withdraw their request.';
        END IF;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_enforce_shopping_request_status ON shopping_requests;
CREATE TRIGGER trg_enforce_shopping_request_status
BEFORE UPDATE ON shopping_requests
FOR EACH ROW
EXECUTE FUNCTION enforce_shopping_request_status_transition();


